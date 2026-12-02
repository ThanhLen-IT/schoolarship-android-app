package com.example.myapplication;

import static org.junit.Assert.*;

import android.app.Activity;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import androidx.appcompat.app.AlertDialog;

import okhttp3.mockwebserver.*;

import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w393dp-h852dp-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class ScholarshipLifecycleUiTest {
    private MockWebServer server;
    private Field apiField;
    private Retrofit original;
    private final List<ActivityController<?>> controllers = new ArrayList<>();
    private volatile String browsePath;
    private static final String EXPIRED =
            "{\"id\":7,\"title\":\"Past"
                + " scholarship\",\"status\":\"published\",\"deadline\":\"2020-01-01\",\"is_expired\":true,\"official_url\":\"https://example.test/scholarship\"}";

    private MockResponse json(String body) {
        return new MockResponse().setHeader("Content-Type", "application/json").setBody(body);
    }

    @Before
    public void setup() throws Exception {
        TokenManager token = new TokenManager(RuntimeEnvironment.getApplication());
        token.saveToken("lifecycle-fixture");
        token.saveUser("fixture@lifecycle.test", "Fixture");
        server = new MockWebServer();
        server.setDispatcher(
                new Dispatcher() {
                    @Override
                    public MockResponse dispatch(RecordedRequest request) {
                        String p = request.getPath();
                        if (p.startsWith("/api/scholarships/filters"))
                            return json(
                                    "{\"success\":true,\"data\":{\"countries\":[],\"types\":[],\"majors\":[],\"study_levels\":[]}}");
                        if (p.startsWith("/api/scholarships?")) {
                            browsePath = p;
                            return json(
                                    p.contains("availability=expired")
                                            ? "{\"success\":true,\"total\":1,\"totalPages\":1,\"data\":["
                                                    + EXPIRED
                                                    + "]}"
                                            : "{\"success\":true,\"total\":0,\"totalPages\":0,\"data\":[]}");
                        }
                        if (p.startsWith("/api/scholarships/7"))
                            return json("{\"success\":true,\"data\":" + EXPIRED + "}");
                        if (p.startsWith("/api/users/saved"))
                            return json("{\"success\":true,\"data\":[" + EXPIRED + "]}");
                        if (p.startsWith("/api/mentors/9"))
                            return json(
                                    "{\"success\":true,\"data\":{\"mentor\":{\"id\":9,\"full_name\":\"Mentor\",\"can_apply_for_mentoring\":false}}}");
                        return new MockResponse()
                                .setResponseCode(404)
                                .setBody("{\"success\":false}");
                    }
                });
        server.start();
        apiField = ApiClient.class.getDeclaredField("retrofit");
        apiField.setAccessible(true);
        original = (Retrofit) apiField.get(null);
        apiField.set(
                null,
                new Retrofit.Builder()
                        .baseUrl(server.url("/"))
                        .callbackExecutor(
                                command ->
                                        new android.os.Handler(Looper.getMainLooper())
                                                .post(command))
                        .addConverterFactory(GsonConverterFactory.create())
                        .build());
    }

    @After
    public void cleanup() throws Exception {
        for (ActivityController<?> c : controllers) c.pause().stop().destroy();
        new TokenManager(RuntimeEnvironment.getApplication()).clear();
        apiField.set(null, original);
        server.shutdown();
    }

    private <T extends Activity> T open(Class<T> type, Intent intent) {
        ActivityController<T> c = Robolectric.buildActivity(type, intent).setup();
        controllers.add(c);
        return c.get();
    }

    private void await(BooleanSupplier done) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!done.getAsBoolean() && System.nanoTime() < end) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
        assertTrue("UI did not receive fixture", done.getAsBoolean());
    }

    private <T extends View> T find(View root, Class<T> type, String text) {
        if (type.isInstance(root)
                && (text == null
                        || root instanceof TextView
                                && text.equals(((TextView) root).getText().toString())))
            return type.cast(root);
        if (root instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++) {
                T f = find(((ViewGroup) root).getChildAt(i), type, text);
                if (f != null) return f;
            }
        return null;
    }

    @Test
    public void selectingExpiredCallsServerFilterAndResetReturnsToActive() throws Exception {
        ScholarshipDiscoveryActivity a = open(ScholarshipDiscoveryActivity.class, new Intent());
        await(() -> browsePath != null);
        assertTrue(browsePath.contains("availability=active"));
        Field header = ScholarshipDiscoveryActivity.class.getDeclaredField("headerView");
        header.setAccessible(true);
        View view = (View) header.get(a);
        view.findViewById(R.id.btn_filter_availability).performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        AlertDialog dialog = (AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        dialog.getListView().performItemClick(null, 2, 2);
        await(() -> browsePath.contains("availability=expired"));
        assertEquals(
                "Đã hết hạn",
                ((TextView) view.findViewById(R.id.btn_filter_availability)).getText().toString());
        Field footer = ScholarshipDiscoveryActivity.class.getDeclaredField("footerView");
        footer.setAccessible(true);
        View foot = (View) footer.get(a);
        View reset = view.findViewById(R.id.btn_clear_filters);
        if (reset == null) reset = foot.findViewById(R.id.btn_clear_filters);
        reset.performClick();
        await(() -> browsePath.contains("availability=active"));
    }

    @Test
    public void emptyHomeStillOpensSearchToFindPastScholarships() throws Exception {
        HomeActivity a = open(HomeActivity.class, new Intent());
        await(
                () ->
                        "Tìm học bổng"
                                .equals(
                                        ((TextView) a.findViewById(R.id.tv_view_all_scholarships))
                                                .getText()
                                                .toString()));
        a.findViewById(R.id.tv_view_all_scholarships).performClick();
        Intent next = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(
                ScholarshipDiscoveryActivity.class.getName(), next.getComponent().getClassName());
    }

    @Test
    public void expiredDetailRemainsReadableAndKeepsOfficialLinkAndRanking() throws Exception {
        ScholarshipDetailActivity a =
                open(
                        ScholarshipDetailActivity.class,
                        new Intent().putExtra(ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_ID, "7"));
        await(
                () ->
                        ((TextView) a.findViewById(R.id.chip_deadline))
                                .getText()
                                .toString()
                                .startsWith("Đã hết hạn"));
        assertEquals(
                "Past scholarship",
                ((TextView) a.findViewById(R.id.tv_scholarship_detail_title)).getText().toString());
        assertTrue(a.findViewById(R.id.btn_apply_now).isEnabled());
        assertEquals(
                "Xem xếp hạng mentor",
                ((TextView) a.findViewById(R.id.btn_detail_find_mentor)).getText().toString());
    }

    @Test
    public void expiredSavedScholarshipStillVisible() throws Exception {
        SavedScholarshipsActivity a = open(SavedScholarshipsActivity.class, new Intent());
        androidx.recyclerview.widget.RecyclerView list =
                a.findViewById(R.id.recycler_saved_scholarships);
        await(() -> list.getAdapter().getItemCount() == 1);
        ScholarshipResultAdapter adapter = (ScholarshipResultAdapter) list.getAdapter();
        ScholarshipResultAdapter.ViewHolder holder = adapter.onCreateViewHolder(list, 0);
        adapter.onBindViewHolder(holder, 0);
        assertTrue(holder.tvDeadline.getText().toString().contains("Đã hết hạn"));
        assertEquals("Past scholarship", holder.tvName.getText().toString());
    }

    @Test
    public void expiredMentorHasNoNewApplicationForm() throws Exception {
        MentorDetailActivity a =
                open(
                        MentorDetailActivity.class,
                        new Intent().putExtra("mentor_id", "9").putExtra("scholarship_id", "7"));
        await(
                () ->
                        find(
                                        a.getWindow().getDecorView(),
                                        TextView.class,
                                        "Học bổng đã hết hạn. Không thể đăng ký mentoring mới cho"
                                                + " kỳ này; hồ sơ đang có vẫn tiếp tục.")
                                != null);
        assertNull(find(a.getWindow().getDecorView(), Button.class, "Gửi hồ sơ tới Mentor"));
        assertNotNull(find(a.getWindow().getDecorView(), Button.class, "Mở cuộc trò chuyện"));
    }
}
