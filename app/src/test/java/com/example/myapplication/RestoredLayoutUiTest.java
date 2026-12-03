package com.example.myapplication;

import static org.junit.Assert.*;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Looper;
import android.view.*;
import android.widget.*;

import okhttp3.mockwebserver.*;

import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.io.*;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/** Original XML rendered by Android's native graphics, backed only by local API fixtures. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w393dp-h852dp-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RestoredLayoutUiTest {
    private MockWebServer server;
    private Field apiField;
    private Retrofit original;
    private final List<ActivityController<?>> controllers = new ArrayList<>();
    private volatile boolean mentorMode, failMessage;
    private volatile String reviewBody;
    private final List<String> sentKeys = Collections.synchronizedList(new ArrayList<>());

    private MockResponse json(int status, String body) {
        return new MockResponse()
                .setResponseCode(status)
                .setHeader("Content-Type", "application/json")
                .setBody(body);
    }

    @Before
    public void setup() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        new TokenManager(context).saveToken("restored-ui-fixture");
        new TokenManager(context).saveUser("demo@example.test", "Sinh viên minh họa");
        server = new MockWebServer();
        server.setDispatcher(
                new Dispatcher() {
                    @Override
                    public MockResponse dispatch(RecordedRequest request) {
                        String path = request.getPath();
                        if (path.startsWith("/api/auth/me"))
                            return json(
                                    200,
                                    "{\"success\":true,\"data\":{\"id\":42,\"full_name\":\"Sinh"
                                        + " viên minh"
                                        + " họa\",\"username\":\"demo_student\",\"skills\":[],\"role\":\"user\"}}");
                        if (path.startsWith("/api/mentors/9/reviews")) {
                            reviewBody = request.getBody().readUtf8();
                            return json(201, "{\"success\":true}");
                        }
                        if (path.startsWith("/api/chat/conversations/11/messages")
                                && "POST".equals(request.getMethod())) {
                            try {
                                sentKeys.add(
                                        new JSONObject(request.getBody().readUtf8())
                                                .getString("client_message_id"));
                            } catch (Exception e) {
                                throw new AssertionError(e);
                            }
                            return json(
                                    failMessage ? 503 : 201,
                                    failMessage
                                            ? "{\"success\":false,\"message\":\"Mất kết nối thử"
                                                    + " nghiệm\"}"
                                            : "{\"success\":true}");
                        }
                        if (path.startsWith("/api/chat/conversations/11/messages"))
                            return json(
                                    200,
                                    "{\"success\":true,\"hasMore\":false,\"data\":[{\"id\":1,\"sender_id\":9,\"message\":\"Chào"
                                        + " bạn, mình đã nhận hồ sơ"
                                        + " mentoring.\",\"created_at\":\"2026-12-03T02:20:00.000Z\"},{\"id\":2,\"sender_id\":42,\"message\":\"Em"
                                        + " cảm ơn mentor. Em sẽ chuẩn bị"
                                        + " CV.\",\"created_at\":\"2026-12-03T02:21:00.000Z\"}]}");
                        if (path.startsWith("/api/chat/conversations/11/read"))
                            return json(200, "{\"success\":true}");
                        if (path.startsWith("/api/chat/conversations"))
                            return json(
                                    200,
                                    "{\"success\":true,\"totalPages\":1,\"data\":[{\"id\":11,\"peer_id\":9,\"peer_name\":\"Mentor"
                                        + " minh họa\",\"last_message\":\"Mình đã nhận hồ sơ của"
                                        + " bạn.\",\"last_message_at\":\"2026-12-03T02:20:00.000Z\",\"unread_count\":2}]}");
                        if (path.startsWith("/api/mentoring/applications/mine"))
                            return json(
                                    200,
                                    "{\"success\":true,\"data\":[{\"id\":11,\"mentor_id\":9,\"mentee_id\":42,\"mentor_name\":\"Mentor"
                                        + " minh họa\",\"mentee_name\":\"Sinh viên minh"
                                        + " họa\",\"scholarship_title\":\"Học bổng nghiên cứu"
                                        + " 2027\",\"introduction\":\"Mong được góp ý hồ sơ và kế"
                                        + " hoạch học tập.\",\"status\":\""
                                            + (mentorMode ? "pending" : "in_progress")
                                            + "\",\"viewer_role\":\""
                                            + (mentorMode ? "mentor" : "mentee")
                                            + "\",\"created_at\":\"2026-12-03T02:20:00.000Z\"}]}");
                        if (path.startsWith("/api/notifications"))
                            return json(
                                    200,
                                    "{\"success\":true,\"totalPages\":1,\"data\":[{\"id\":3,\"title\":\"Mentor"
                                        + " đã nhận hồ sơ\",\"content\":\"Bạn có thể tiếp tục trao"
                                        + " đổi với"
                                        + " mentor.\",\"type\":\"mentoring\",\"reference_id\":11,\"is_read\":false,\"created_at\":\"2026-12-03T02:20:00.000Z\"}]}");
                        return json(200, "{\"success\":true,\"totalPages\":1,\"data\":[]}");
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
                                r -> new android.os.Handler(Looper.getMainLooper()).post(r))
                        .addConverterFactory(GsonConverterFactory.create())
                        .build());
    }

    @After
    public void cleanup() throws Exception {
        for (ActivityController<?> c : controllers) c.pause().stop().destroy();
        RealtimeClient.get().disconnect();
        new TokenManager(RuntimeEnvironment.getApplication()).clear();
        apiField.set(null, original);
        server.shutdown();
    }

    private <T extends Activity> T open(Class<T> type, Intent intent) {
        ActivityController<T> c = Robolectric.buildActivity(type, intent).setup();
        controllers.add(c);
        return c.get();
    }

    private void layout(Activity a) {
        View root = a.findViewById(android.R.id.content);
        root.measure(
                View.MeasureSpec.makeMeasureSpec(393, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(852, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 393, 852);
    }

    private void await(BooleanSupplier condition) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!condition.getAsBoolean() && System.nanoTime() < end) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            for (ActivityController<?> c : controllers) layout(c.get());
            Thread.sleep(10);
        }
        assertTrue("Restored UI did not receive the API fixture", condition.getAsBoolean());
    }

    private void capture(Activity a, String name) throws Exception {
        layout(a);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        layout(a);
        Bitmap bitmap = Bitmap.createBitmap(393, 852, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        a.findViewById(android.R.id.content).draw(canvas);
        File module = new File(System.getProperty("user.dir"));
        if (!"app".equals(module.getName())) module = new File(module, "app");
        File directory = new File(module, "build/reports/tests/restored-ui");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        File file = new File(directory, name + ".png");
        try (FileOutputStream out = new FileOutputStream(file)) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out));
        }
        bitmap.recycle();
        assertTrue("Native Android preview must contain rendered pixels", file.length() > 2000);
    }

    @Test
    public void originalScreensRenderApiFixtures() throws Exception {
        MessagesActivity messages = open(MessagesActivity.class, new Intent());
        await(() -> messages.findViewById(R.id.tv_conv_name) != null);
        capture(messages, "messages");
        ChatDetailActivity chat =
                open(
                        ChatDetailActivity.class,
                        new Intent()
                                .putExtra("conversation_id", "11")
                                .putExtra("peer_name", "Mentor minh họa"));
        await(() -> chat.findViewById(R.id.tv_message_text) != null);
        capture(chat, "chat");
        NotificationsActivity notices = open(NotificationsActivity.class, new Intent());
        await(() -> notices.findViewById(R.id.tv_notif_title) != null);
        capture(notices, "notifications");
        MyApplicationsActivity applications = open(MyApplicationsActivity.class, new Intent());
        await(() -> applications.findViewById(R.id.tv_application_objective) != null);
        capture(applications, "applications");
    }

    @Test
    public void originalMentorManagementUsesRealApplicationRows() throws Exception {
        mentorMode = true;
        MenteeManagementActivity a = open(MenteeManagementActivity.class, new Intent());
        await(() -> a.findViewById(R.id.tv_mentee_name) != null);
        assertEquals(
                "Sinh viên minh họa",
                ((TextView) a.findViewById(R.id.tv_mentee_name)).getText().toString());
        assertEquals("1", ((TextView) a.findViewById(R.id.tv_count_pending)).getText().toString());
        assertEquals(
                "Tất cả (1)",
                ((TextView) a.findViewById(R.id.chip_filter_all)).getText().toString());
        assertEquals(
                "Chờ duyệt (1)",
                ((TextView) a.findViewById(R.id.chip_filter_pending)).getText().toString());
        capture(a, "mentee-management");
    }

    @Test
    public void restoredReviewSendsOnlyAfterSubmitAndKeepsApplicationScope() throws Exception {
        MentorReviewActivity a =
                open(
                        MentorReviewActivity.class,
                        new Intent()
                                .putExtra("application_id", "11")
                                .putExtra("mentor_id", "9")
                                .putExtra(MentorReviewActivity.EXTRA_MENTOR_NAME, "Mentor minh họa")
                                .putExtra(
                                        MentorReviewActivity.EXTRA_SCHOLARSHIP_NAME,
                                        "Học bổng nghiên cứu 2027"));
        a.findViewById(R.id.iv_star_4).performClick();
        assertNull(reviewBody);
        ((EditText) a.findViewById(R.id.et_review_content)).setText("Mentor phản hồi rõ ràng.");
        capture(a, "mentor-review");
        a.findViewById(R.id.btn_submit_review).performClick();
        await(a::isFinishing);
        JSONObject body = new JSONObject(reviewBody);
        assertEquals("11", body.getString("application_id"));
        assertEquals(4, body.getInt("rating"));
        assertEquals("Mentor phản hồi rõ ràng.", body.getString("comment"));
    }

    @Test
    public void restoredChatKeepsDraftAndIdempotencyKeyAfterSendFailure() throws Exception {
        ChatDetailActivity a =
                open(ChatDetailActivity.class, new Intent().putExtra("conversation_id", "11"));
        await(() -> a.findViewById(R.id.tv_message_text) != null);
        EditText input = a.findViewById(R.id.et_message);
        input.setText("Tin nhắn kiểm tra gửi lại");
        failMessage = true;
        a.findViewById(R.id.btn_send).performClick();
        await(() -> sentKeys.size() == 1 && a.findViewById(R.id.btn_send).isEnabled());
        assertEquals("Tin nhắn kiểm tra gửi lại", input.getText().toString());
        failMessage = false;
        a.findViewById(R.id.btn_send).performClick();
        await(() -> sentKeys.size() == 2 && input.getText().length() == 0);
        assertEquals(sentKeys.get(0), sentKeys.get(1));
    }
}
