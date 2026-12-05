package com.example.myapplication;

import static org.junit.Assert.*;

import android.app.*;
import android.content.*;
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

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w393dp-h852dp-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class AccountRealtimeUiTest {
    private MockWebServer server;
    private Field apiField;
    private Retrofit original;
    private final List<ActivityController<?>> controllers = new ArrayList<>();
    private final List<RecordedRequest> requests = Collections.synchronizedList(new ArrayList<>());
    private volatile boolean wrongPassword;
    private volatile boolean deadlineReminders;

    @Before
    public void setup() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        new TokenManager(app).saveToken("account-fixture-token");
        server = new MockWebServer();
        server.setDispatcher(
                new Dispatcher() {
                    @Override
                    public MockResponse dispatch(RecordedRequest r) {
                        requests.add(r);
                        if (r.getPath().equals("/api/notifications/preferences")) {
                            if ("PUT".equals(r.getMethod())) deadlineReminders = r.getBody().readUtf8().contains("true");
                            return new MockResponse().setHeader("Content-Type", "application/json")
                                    .setBody("{\"success\":true,\"data\":{\"deadline_reminders\":" + deadlineReminders + "}}");
                        }
                        if (r.getPath().equals("/api/auth/change-password"))
                            return new MockResponse()
                                    .setHeader("Content-Type", "application/json")
                                    .setResponseCode(wrongPassword ? 400 : 200)
                                    .setBody(
                                            wrongPassword
                                                    ? "{\"success\":false,\"message\":\"Mật khẩu"
                                                            + " hiện tại không đúng.\"}"
                                                    : "{\"success\":true}");
                        return new MockResponse()
                                .setHeader("Content-Type", "application/json")
                                .setBody("{\"success\":true,\"totalPages\":1,\"data\":[]}");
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
        BackgroundNotificationService.disable(RuntimeEnvironment.getApplication());
        new TokenManager(RuntimeEnvironment.getApplication()).clear();
        androidx.core.app.NotificationManagerCompat.from(RuntimeEnvironment.getApplication())
                .cancelAll();
        apiField.set(null, original);
        server.shutdown();
    }

    private <T extends Activity> T open(Class<T> type) {
        ActivityController<T> c = Robolectric.buildActivity(type).setup();
        controllers.add(c);
        return c.get();
    }

    private void await(BooleanSupplier done) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!done.getAsBoolean() && System.nanoTime() < end) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
        assertTrue("Fixture response did not reach UI", done.getAsBoolean());
    }

    @Test
    public void deadlineReminderChoiceIsSavedOnServerAndScholarshipNoticeOpensDetail() throws Exception {
        NotificationsActivity a = open(NotificationsActivity.class);
        a.findViewById(R.id.btn_deadline_reminders).performClick();
        await(() -> org.robolectric.shadows.ShadowDialog.getLatestDialog() != null
                && org.robolectric.shadows.ShadowDialog.getLatestDialog().isShowing());
        androidx.appcompat.app.AlertDialog dialog = (androidx.appcompat.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertEquals(1, dialog.getListView().getCheckedItemPosition());
        dialog.getListView().performItemClick(null, 0, 0);
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
        await(() -> deadlineReminders && a.findViewById(R.id.btn_deadline_reminders).isEnabled());
        a.findViewById(R.id.btn_deadline_reminders).performClick();
        await(() -> org.robolectric.shadows.ShadowDialog.getLatestDialog() != dialog
                && org.robolectric.shadows.ShadowDialog.getLatestDialog().isShowing());
        androidx.appcompat.app.AlertDialog second = (androidx.appcompat.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertEquals(0, second.getListView().getCheckedItemPosition());
        second.dismiss();
        MobileData.Notice notice = new MobileData.Notice();notice.id="42";notice.type="scholarship_deadline";notice.reference_id="55";
        Method open = NotificationsActivity.class.getDeclaredMethod("open", MobileData.Notice.class);open.setAccessible(true);open.invoke(a, notice);
        await(() -> notice.is_read);
        Intent detail = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(ScholarshipDetailActivity.class.getName(), detail.getComponent().getClassName());
        assertEquals("55", detail.getStringExtra(ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_ID));
    }

    @Test
    public void settingsOpensCurrentPasswordScreen() {
        AccountSettingsActivity a = open(AccountSettingsActivity.class);
        a.findViewById(R.id.row_change_password).performClick();
        assertEquals(
                ChangePasswordActivity.class.getName(),
                Shadows.shadowOf(a).getNextStartedActivity().getComponent().getClassName());
    }

    @Test
    public void invalidPasswordDoesNotSendRequestAndWrongCurrentKeepsSession() throws Exception {
        ChangePasswordActivity a = open(ChangePasswordActivity.class);
        EditText current = a.findViewById(R.id.et_reset_token),
                next = a.findViewById(R.id.et_new_password),
                confirm = a.findViewById(R.id.et_confirm_password);
        Button submit = a.findViewById(R.id.btn_update_password);
        submit.performClick();
        assertNotNull(current.getError());
        assertTrue(requests.isEmpty());
        current.setText("Password123");
        next.setText("Password123");
        confirm.setText("Password123");
        submit.performClick();
        assertNotNull(next.getError());
        assertTrue(requests.isEmpty());
        next.setText("NewPassword123");
        confirm.setText("mismatch");
        submit.performClick();
        assertNotNull(confirm.getError());
        assertTrue(requests.isEmpty());
        confirm.setText("NewPassword123");
        wrongPassword = true;
        submit.performClick();
        assertFalse(submit.isEnabled());
        await(() -> submit.isEnabled());
        assertEquals("account-fixture-token", new TokenManager(a).getToken());
        assertFalse(current.isSaveEnabled());
        assertTrue(
                (a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE)
                        != 0);
    }

    @Test
    public void successUsesAuthenticatedChangeApiAndClearsSession() throws Exception {
        ChangePasswordActivity a = open(ChangePasswordActivity.class);
        ((EditText) a.findViewById(R.id.et_reset_token)).setText("Password123");
        ((EditText) a.findViewById(R.id.et_new_password)).setText("NewPassword123");
        ((EditText) a.findViewById(R.id.et_confirm_password)).setText("NewPassword123");
        a.findViewById(R.id.btn_update_password).performClick();
        await(() -> new TokenManager(a).getToken() == null);
        RecordedRequest request = requests.get(0);
        assertEquals("POST", request.getMethod());
        assertEquals("/api/auth/change-password", request.getPath());
        assertEquals("Bearer account-fixture-token", request.getHeader("Authorization"));
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("Password123", body.getString("current_password"));
        assertEquals("NewPassword123", body.getString("new_password"));
        assertFalse(body.has("token"));
        Intent target = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(
                PasswordChangeSuccessActivity.class.getName(),
                target.getComponent().getClassName());
        assertTrue((target.getFlags() & Intent.FLAG_ACTIVITY_CLEAR_TASK) != 0);
    }

    @Test
    public void backgroundIsOptInAndNotificationDedupIsAccountScoped() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        assertFalse(BackgroundNotificationService.enabled(app));
        Shadows.shadowOf((Application) app)
                .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        RealtimeClient client = RealtimeClient.get();
        Method show =
                RealtimeClient.class.getDeclaredMethod("show", JSONObject.class, String.class);
        show.setAccessible(true);
        String token = "header.eyJpZCI6IjcyMSJ9.signature";
        new TokenManager(app).saveToken(token);
        JSONObject n =
                new JSONObject(
                        "{\"id\":\"17\",\"title\":\"New notice\",\"content\":\"Open"
                                + " app\",\"type\":\"support\",\"is_read\":false}");
        show.invoke(client, n, token);
        show.invoke(client, n, token);
        NotificationManager manager =
                (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        assertEquals(1, manager.getActiveNotifications().length);
        new TokenManager(app).saveToken("account-fixture-token");
        show.invoke(client, new JSONObject("{\"id\":\"18\",\"title\":\"Old account\"}"), token);
        assertEquals(1, manager.getActiveNotifications().length);
        SessionStore.clear(app);
        assertEquals(0, manager.getActiveNotifications().length);
        assertFalse(BackgroundNotificationService.enabled(app));
    }
}
