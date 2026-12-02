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
public class P1UiTest {
    private MockWebServer server;
    private Field apiField;
    private Retrofit original;
    private final List<ActivityController<?>> controllers = new ArrayList<>();
    private volatile String profileBody, applicationBody, outcomeBody;
    private volatile boolean failOutcome;
    private static final String USER =
            "{\"id\":42,\"email\":\"p1@test.local\",\"full_name\":\"Lên\",\"username\":\"len123\",\"skills\":[],\"role\":\"user\"}";

    private MockResponse json(int code, String body) {
        return new MockResponse()
                .setResponseCode(code)
                .setHeader("Content-Type", "application/json")
                .setBody(body);
    }

    @Before
    public void setup() throws Exception {
        TokenManager token = new TokenManager(RuntimeEnvironment.getApplication());
        token.saveToken("p1-fixture-token");
        token.saveUser("p1@test.local", "Lên");
        server = new MockWebServer();
        server.setDispatcher(
                new Dispatcher() {
                    @Override
                    public MockResponse dispatch(RecordedRequest r) {
                        String p = r.getPath();
                        if (p.startsWith("/api/auth/me"))
                            return json(200, "{\"success\":true,\"data\":" + USER + "}");
                        if (p.startsWith("/api/users/profile")) {
                            profileBody = r.getBody().readUtf8();
                            com.google.gson.JsonObject data =
                                    com.google.gson.JsonParser.parseString(profileBody)
                                            .getAsJsonObject();
                            data.addProperty("id", 42);
                            data.addProperty("role", "user");
                            return json(200, "{\"success\":true,\"data\":" + data + "}");
                        }
                        if (p.startsWith("/api/scholarships?"))
                            return json(
                                    200,
                                    "{\"success\":true,\"totalPages\":1,\"data\":[{\"id\":7,\"title\":\"UIT"
                                        + " Scholarship\"}]}");
                        if (p.startsWith("/api/mentors?"))
                            return json(
                                    200,
                                    "{\"success\":true,\"totalPages\":1,\"data\":[{\"id\":9,\"full_name\":\"New"
                                        + " Mentor\",\"username\":\"new_mentor\",\"role\":\"mentor\",\"is_mentor\":true}]}");
                        if (p.startsWith("/api/mentors/9?scholarship_id=7"))
                            return json(
                                    200,
                                    "{\"success\":true,\"data\":{\"mentor\":{\"id\":9,\"full_name\":\"New"
                                        + " Mentor\",\"username\":\"new_mentor\"}}}");
                        if (p.startsWith("/api/mentoring/applications/with-cv")) {
                            applicationBody = r.getBody().readUtf8();
                            return json(201, "{\"success\":true,\"data\":{\"id\":11}}");
                        }
                        if (p.startsWith("/api/mentoring/applications/11/outcome-submissions")) {
                            outcomeBody = r.getBody().readUtf8();
                            return failOutcome
                                    ? json(
                                            409,
                                            "{\"success\":false,\"message\":\"Đã có minh chứng chờ"
                                                + " duyệt\"}")
                                    : json(201, "{\"success\":true}");
                        }
                        if (p.startsWith("/api/mentoring/applications/mine"))
                            return json(
                                    200,
                                    "{\"success\":true,\"data\":[{\"id\":11,\"status\":\"completed\",\"viewer_role\":\"mentee\",\"scholarship_outcome\":\"pending\",\"outcome_submission_id\":21,\"outcome_submission_status\":\"rejected\",\"outcome_review_note\":\"Cần"
                                        + " PDF rõ hơn\"}]}");
                        return json(404, "{\"success\":false}");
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
        ProfileStore.prefs(RuntimeEnvironment.getApplication()).edit().clear().commit();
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
        assertTrue("UI fixture timed out", done.getAsBoolean());
    }

    private <T extends View> T find(View root, Class<T> type, String text) {
        if (type.isInstance(root)
                && (text == null
                        || root instanceof TextView
                                && text.equals(((TextView) root).getText().toString())))
            return type.cast(root);
        if (root instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++) {
                T found = find(((ViewGroup) root).getChildAt(i), type, text);
                if (found != null) return found;
            }
        return null;
    }

    private void inputs(View root, List<EditText> out) {
        if (root instanceof EditText) out.add((EditText) root);
        if (root instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++)
                inputs(((ViewGroup) root).getChildAt(i), out);
    }

    @Test
    public void profileEditsAllFieldsAndDoesNotShowSampleEducation() throws Exception {
        PersonalProfileActivity a = open(PersonalProfileActivity.class, new Intent());
        await(() -> "len123".equals(ProfileStore.prefs(a).getString("username", "")));
        assertEquals(
                "Chưa cập nhật trường học",
                ((TextView) a.findViewById(R.id.tv_education_school)).getText().toString());
        assertEquals(View.GONE, a.findViewById(R.id.iv_profile_verified).getVisibility());
        a.findViewById(R.id.btn_follow_user).performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        AlertDialog d = (AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        List<EditText> inputs = new ArrayList<>();
        inputs(d.getWindow().getDecorView(), inputs);
        assertEquals(6, inputs.size());
        String[] values = {
            "@new_len", "Tên mới", "UIT", "Networks", "Giới thiệu thật", "Linux, SQL"
        };
        for (int i = 0; i < 6; i++) inputs.get(i).setText(values[i]);
        d.getButton(-1).performClick();
        await(() -> !d.isShowing());
        assertTrue(profileBody.contains("full_name"));
        assertTrue(profileBody.contains("university"));
        assertTrue(profileBody.contains("major"));
        assertTrue(profileBody.contains("bio"));
        assertTrue(profileBody.contains("skills"));
        assertEquals(
                "UIT", ((TextView) a.findViewById(R.id.tv_education_school)).getText().toString());
        assertEquals("Linux, SQL", ProfileStore.prefs(a).getString("skills", ""));
        a.findViewById(R.id.iv_profile_avatar).performClick();
        assertEquals(
                Intent.ACTION_GET_CONTENT,
                Shadows.shadowOf(a).getNextStartedActivity().getAction());
    }

    @Test
    public void oldRegistrationRedirectsAndNewMentorCanBeSelectedWithoutRanking() throws Exception {
        MenteeRegistrationActivity old = open(MenteeRegistrationActivity.class, new Intent());
        Intent redirected = Shadows.shadowOf(old).getNextStartedActivity();
        assertTrue(old.isFinishing());
        assertEquals(
                MentorDirectoryActivity.class.getName(), redirected.getComponent().getClassName());
        MentorDirectoryActivity a =
                open(
                        MentorDirectoryActivity.class,
                        new Intent()
                                .putExtra("scholarship_id", "7")
                                .putExtra("scholarship_title", "UIT Scholarship"));
        await(
                () ->
                        find(a.getWindow().getDecorView(), Button.class, "Xem hồ sơ và đăng ký")
                                != null);
        find(a.getWindow().getDecorView(), Button.class, "Xem hồ sơ và đăng ký").performClick();
        Intent next = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals("9", next.getStringExtra("mentor_id"));
        assertEquals("7", next.getStringExtra("scholarship_id"));
        MentorDetailActivity detail = open(MentorDetailActivity.class, next);
        await(
                () ->
                        find(
                                        detail.getWindow().getDecorView(),
                                        Button.class,
                                        "Gửi hồ sơ tới Mentor")
                                != null);
        find(detail.getWindow().getDecorView(), Button.class, "Gửi hồ sơ tới Mentor")
                .performClick();
        assertNull(applicationBody);
        java.io.File cv = new java.io.File(detail.getCacheDir(), "p1-cv.pdf");
        java.nio.file.Files.write(
                cv.toPath(),
                "%PDF-1.7\nfixture CV".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        Field cvField = MentorDetailActivity.class.getDeclaredField("cv");
        cvField.setAccessible(true);
        cvField.set(detail, android.net.Uri.fromFile(cv));
        find(detail.getWindow().getDecorView(), EditText.class, null)
                .setText("Giúp tôi chuẩn bị hồ sơ");
        find(detail.getWindow().getDecorView(), Button.class, "Gửi hồ sơ tới Mentor")
                .performClick();
        await(detail::isFinishing);
        assertTrue(applicationBody.contains("name=\"cv\""));
        assertTrue(applicationBody.contains("name=\"mentor_id\""));
        assertTrue(applicationBody.contains("name=\"scholarship_id\""));
        cv.delete();
    }

    @Test
    public void rejectedResultShowsReasonAndLinksToResubmission() throws Exception {
        MyApplicationsActivity a = open(MyApplicationsActivity.class, new Intent());
        await(
                () ->
                        find(
                                        a.getWindow().getDecorView(),
                                        Button.class,
                                        "Gửi lại minh chứng kết quả")
                                != null);
        assertNotNull(
                find(
                        a.getWindow().getDecorView(),
                        TextView.class,
                        "Minh chứng bị từ chối: Cần PDF rõ hơn"));
        find(a.getWindow().getDecorView(), Button.class, "Gửi lại minh chứng kết quả")
                .performClick();
        Intent next = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(SubmitOutcomeActivity.class.getName(), next.getComponent().getClassName());
        assertEquals("11", next.getStringExtra("application_id"));
    }

    @Test
    public void failedEvidenceSubmissionStaysOpenAndSuccessfulSubmissionFinishes()
            throws Exception {
        SubmitOutcomeActivity a =
                open(SubmitOutcomeActivity.class, new Intent().putExtra("application_id", "11"));
        java.io.File pdf = new java.io.File(a.getCacheDir(), "p1-outcome.pdf");
        java.nio.file.Files.write(
                pdf.toPath(),
                "%PDF-1.7\nfixture".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        Field evidence = SubmitOutcomeActivity.class.getDeclaredField("evidence");
        evidence.setAccessible(true);
        evidence.set(a, android.net.Uri.fromFile(pdf));
        failOutcome = true;
        find(a.getWindow().getDecorView(), Button.class, "Gửi minh chứng").performClick();
        await(
                () ->
                        outcomeBody != null
                                && find(
                                                a.getWindow().getDecorView(),
                                                Button.class,
                                                "Gửi minh chứng")
                                        != null);
        assertFalse(a.isFinishing());
        assertTrue(outcomeBody.contains("name=\"evidence_file\""));
        assertTrue(outcomeBody.contains("awarded"));
        failOutcome = false;
        find(a.getWindow().getDecorView(), Button.class, "Gửi minh chứng").performClick();
        await(a::isFinishing);
        pdf.delete();
    }
}
