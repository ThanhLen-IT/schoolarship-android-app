package com.example.myapplication;

import static org.junit.Assert.*;

import android.os.Looper;
import android.content.Intent;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import java.lang.reflect.Field;
import java.util.function.BooleanSupplier;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w393dp-h852dp-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class ScholarshipDiscoveryTest {
    private MockWebServer server;
    private volatile String lastPath = "";
    private Retrofit original;
    private Field retrofitField;
    private ActivityController<ScholarshipDiscoveryActivity> controller;
    private ActivityController<HomeActivity> homeController;

    @Before
    public void setupApi() throws Exception {
        server = new MockWebServer();
        server.setDispatcher(new Dispatcher() {
            @Override public MockResponse dispatch(RecordedRequest request) {
                String body;
                if (request.getPath().startsWith("/api/scholarships/filters")) {
                    body = "{\"success\":true,\"data\":{\"countries\":[\"Japan\"],\"types\":[\"full\"],\"program_types\":[\"exchange\"],\"type_options\":[{\"value\":\"full\",\"label\":\"Toàn phần\"}],\"program_options\":[{\"value\":\"exchange\",\"label\":\"Trao đổi ngắn hạn\"}],\"country_options\":[{\"value\":\"Japan\",\"label\":\"Nhật Bản\"}],\"majors\":[\"Khoa học máy tính\",\"Computer\"],\"major_options\":[{\"value\":\"computer_science\",\"label\":\"Khoa học máy tính\"},{\"value\":\"Computer\",\"label\":\"Computer\"}],\"study_levels\":[\"bachelor\"]}}";
                } else {
                    if (request.getPath().startsWith("/api/scholarships?")) lastPath = request.getPath();
                    StringBuilder rows = new StringBuilder();
                    for (int i = 1; i <= 6; i++) {
                        if (i > 1) rows.append(',');
                        rows.append("{\"id\":").append(i).append(",\"title\":\"Scholarship ").append(i)
                            .append("\",\"country\":\"Japan\",\"study_levels\":[\"bachelor\"]}");
                    }
                    body = "{\"success\":true,\"total\":6,\"totalPages\":1,\"data\":[" + rows + "]}";
                }
                return new MockResponse().setHeader("Content-Type", "application/json").setBody(body);
            }
        });
        server.start();
        retrofitField = ApiClient.class.getDeclaredField("retrofit");
        retrofitField.setAccessible(true);
        original = (Retrofit) retrofitField.get(null);
        retrofitField.set(null, new Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create()).build());
    }

    @After
    public void cleanup() throws Exception {
        if (controller != null) controller.pause().stop().destroy();
        if (homeController != null) homeController.pause().stop().destroy();
        retrofitField.set(null, original);
        server.shutdown();
    }

    private void await(BooleanSupplier ready) throws Exception {
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (!ready.getAsBoolean() && System.nanoTime() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue("API result did not reach the screen", ready.getAsBoolean());
    }

    private RecyclerView loadDiscovery(Intent intent) throws Exception {
        controller = Robolectric.buildActivity(ScholarshipDiscoveryActivity.class, intent).setup();
        ScholarshipDiscoveryActivity activity = controller.get();
        RecyclerView list = activity.findViewById(R.id.recycler_scholarship_results);
        await(() -> list.getAdapter().getItemCount() == 8);
        View root = activity.findViewById(R.id.main);
        root.measure(View.MeasureSpec.makeMeasureSpec(393, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(852, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 393, 852);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertFalse(activity.isFinishing());
        return list;
    }

    private void swipe(RecyclerView list, float fromY, float toY) {
        long start = SystemClock.uptimeMillis();
        for (int i = 0; i <= 12; i++) {
            int action = i == 0 ? MotionEvent.ACTION_DOWN : i == 12 ? MotionEvent.ACTION_UP : MotionEvent.ACTION_MOVE;
            MotionEvent event = MotionEvent.obtain(start, start + i * 40, action,
                195, fromY + (toY - fromY) * i / 12, 0);
            list.dispatchTouchEvent(event);
            event.recycle();
        }
        list.stopScroll();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    @Test
    public void openingDiscoveryAndSwipingToSixthResultDoesNotCrash() throws Exception {
        RecyclerView list = loadDiscovery(new Intent());
        for (int i = 0; i < 3; i++) swipe(list, 780, 100);
        assertNotNull("Sixth scholarship must be reachable", list.findViewHolderForAdapterPosition(6));
        for (int i = 0; i < 3; i++) swipe(list, 100, 780);
        assertNotNull("Filter header must be reachable again", list.findViewHolderForAdapterPosition(0));
    }

    @Test
    public void homeViewAllOpensDiscoveryWithLoadedResults() throws Exception {
        homeController = Robolectric.buildActivity(HomeActivity.class).setup();
        HomeActivity home = homeController.get();
        RecyclerView homeList=home.findViewById(R.id.recycler_home_scholarships);
        await(()->homeList.getAdapter().getItemCount()>1);
        HomeMentorsUiTest.card(homeList,homeList.getAdapter().getItemCount()-1).performClick();
        Intent intent = Shadows.shadowOf(home).getNextStartedActivity();
        assertNotNull(intent);
        assertEquals(ScholarshipDiscoveryActivity.class.getName(), intent.getComponent().getClassName());
        assertEquals(8, loadDiscovery(intent).getAdapter().getItemCount());
    }
    @Test public void programAndFundingUseSeparateCodesAndVietnameseLabelsThenClearTogether() throws Exception {
        loadDiscovery(new Intent());
        ScholarshipDiscoveryActivity activity=controller.get();
        Field metadata=ScholarshipDiscoveryActivity.class.getDeclaredField("filterOptions");metadata.setAccessible(true);
        await(() -> { try { return metadata.get(activity)!=null; } catch(Exception e) { return false; } });
        Field header=ScholarshipDiscoveryActivity.class.getDeclaredField("headerView");header.setAccessible(true);
        View view=(View)header.get(activity);
        TextView program=view.findViewById(R.id.btn_filter_program),funding=view.findViewById(R.id.btn_filter_funding);
        assertEquals("Loại chương trình", program.getText().toString());
        assertSame(view.findViewById(R.id.layout_program_type_filter), program.getParent());
        // The entire original top-row control, including its chevron, opens the filter.
        view.findViewById(R.id.layout_program_type_filter).performClick();
        androidx.appcompat.app.AlertDialog dialog=(androidx.appcompat.app.AlertDialog)org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertEquals("Trao đổi ngắn hạn",dialog.getListView().getAdapter().getItem(1));
        dialog.getListView().performItemClick(null,1,1);
        await(() -> lastPath.contains("program_type=exchange"));
        assertFalse(lastPath.contains("type=full"));
        funding.performClick();
        dialog=(androidx.appcompat.app.AlertDialog)org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertEquals("Toàn phần",dialog.getListView().getAdapter().getItem(1));
        dialog.getListView().performItemClick(null,1,1);
        await(() -> lastPath.contains("program_type=exchange")&&lastPath.contains("type=full"));
        assertEquals("Toàn phần",funding.getText().toString());
        assertEquals("Trao đổi ngắn hạn",program.getText().toString());
        view.findViewById(R.id.btn_clear_filters).performClick();
        await(() -> !lastPath.contains("program_type=")&&!lastPath.contains("type=full"));
        assertEquals("Loại chương trình",program.getText().toString());
    }

    @Test public void majorLabelsSendCanonicalCodePreserveUnknownAndClear() throws Exception {
        loadDiscovery(new Intent());
        ScholarshipDiscoveryActivity activity = controller.get();
        Field metadata = ScholarshipDiscoveryActivity.class.getDeclaredField("filterOptions");
        metadata.setAccessible(true);
        await(() -> { try { return metadata.get(activity) != null; } catch (Exception e) { return false; } });
        Field header = ScholarshipDiscoveryActivity.class.getDeclaredField("headerView");
        header.setAccessible(true);
        View view = (View) header.get(activity);
        TextView field = view.findViewById(R.id.btn_filter_field);
        field.performClick();
        androidx.appcompat.app.AlertDialog dialog = (androidx.appcompat.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertEquals("Khoa học máy tính", dialog.getListView().getAdapter().getItem(1));
        assertEquals("Computer", dialog.getListView().getAdapter().getItem(2));
        dialog.getListView().performItemClick(null, 1, 1);
        await(() -> lastPath.contains("major=computer_science"));
        assertEquals("Khoa học máy tính", field.getText().toString());
        field.performClick();
        dialog = (androidx.appcompat.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        dialog.getListView().performItemClick(null, 2, 2);
        await(() -> lastPath.contains("major=Computer"));
        view.findViewById(R.id.btn_clear_filters).performClick();
        await(() -> !lastPath.contains("major="));
        assertEquals(activity.getString(R.string.filter_field), field.getText().toString());
    }
    @Test public void scholarshipDetailsPreferMajorLabelsAndAcceptLegacyArrays() {
        com.google.gson.Gson gson = new com.google.gson.Gson();
        assertEquals("Công nghệ thông tin, Computer", gson.fromJson(
            "{\"majors\":[\"information_technology\",\"Computer\"],\"major_labels\":[\"Công nghệ thông tin\",\"Computer\"]}", Scholarship.class).getFieldOfStudy());
        assertEquals("IT, Computer", gson.fromJson("{\"majors\":[\"IT\",\"Computer\"]}", Scholarship.class).getFieldOfStudy());
    }

}
