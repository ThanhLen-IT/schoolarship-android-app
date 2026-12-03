package com.example.myapplication;

import static org.junit.Assert.*;

import android.app.Activity;
import android.content.Intent;
import android.os.Looper;
import android.text.Spanned;
import android.text.style.ClickableSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.gson.Gson;

import okhttp3.mockwebserver.*;

import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w393dp-h852dp-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class UsernameUiTest {
    private MockWebServer server;
    private Field apiField;
    private Retrofit original;
    private final List<ActivityController<?>> controllers = new ArrayList<>();
    private static final String USER =
            "{\"id\":42,\"email\":\"fixture@test.local\",\"full_name\":\"Lên\",\"username\":\"len123\",\"skills\":[],\"role\":\"user\"}";

    private MockResponse json(int status, String body) {
        return new MockResponse()
                .setResponseCode(status)
                .setHeader("Content-Type", "application/json")
                .setBody(body);
    }

    @Before
    public void setup() throws Exception {
        TokenManager token = new TokenManager(RuntimeEnvironment.getApplication());
        token.saveToken("username-fixture-token");
        token.saveUser("fixture@test.local", "Lên");
        server = new MockWebServer();
        server.setDispatcher(
                new Dispatcher() {
                    @Override
                    public MockResponse dispatch(RecordedRequest request) {
                        if (request.getPath().startsWith("/api/auth/me"))
                            return json(200, "{\"success\":true,\"data\":" + USER + "}");
                        if (request.getPath().startsWith("/api/auth/login"))
                            return json(
                                    401,
                                    "{\"success\":false,\"message\":\"Fixture login response\"}");
                        if (request.getPath().startsWith("/api/chat/conversations"))
                            return json(
                                    200,
                                    "{\"success\":true,\"totalPages\":1,\"data\":[{\"id\":11,\"peer_name\":\"Lên\",\"unread_count\":0}]}");
                        if (request.getPath().startsWith("/api/users/search"))
                            return json(
                                    200,
                                    "{\"success\":true,\"total\":1,\"totalPages\":1,\"data\":["
                                            + USER
                                            + "]}");
                        if (request.getPath().startsWith("/api/users/profile")) {
                            String body = request.getBody().readUtf8();
                            if (body.contains("taken123"))
                                return json(
                                        409,
                                        "{\"success\":false,\"message\":\"Username này đã được sử"
                                            + " dụng!\"}");
                            return json(
                                    200,
                                    "{\"success\":true,\"data\":"
                                            + USER.replace("len123", "newlen123")
                                            + "}");
                        }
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

    private <T extends Activity> T open(Class<T> type) {
        ActivityController<T> c = Robolectric.buildActivity(type).setup();
        controllers.add(c);
        return c.get();
    }

    private void await(BooleanSupplier done) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!done.getAsBoolean() && System.nanoTime() < end) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            layoutActivities();
            Thread.sleep(10);
        }
        assertTrue("UI did not receive fixture response", done.getAsBoolean());
    }

    private <T extends View> T find(View root, Class<T> type, String text) {
        if (type.isInstance(root)
                && (text == null
                        || root instanceof TextView
                                && text.equals(((TextView) root).getText().toString())))
            return type.cast(root);
        if (root instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++) {
                T match = find(((ViewGroup) root).getChildAt(i), type, text);
                if (match != null) return match;
            }
        return null;
    }

    private void clickRow(View view) {
        while (view != null && !view.hasOnClickListeners())
            view = view.getParent() instanceof View ? (View) view.getParent() : null;
        assertNotNull("A clickable original row is required", view);
        view.performClick();
    }

    private void layoutActivities() {
        for (ActivityController<?> c : controllers) {
            View root = c.get().findViewById(android.R.id.content);
            root.measure(
                    View.MeasureSpec.makeMeasureSpec(393, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(852, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 393, 852);
        }
    }

    @Test
    public void usernameLoginIsSentToApiInsteadOfBlockedAsInvalidEmail() throws Exception {
        SignInActivity a = open(SignInActivity.class);
        ((EditText) a.findViewById(R.id.et_email)).setText("@len123");
        ((EditText) a.findViewById(R.id.et_password)).setText("Password123");
        a.findViewById(R.id.btn_login).performClick();
        RecordedRequest r = server.takeRequest(5, TimeUnit.SECONDS);
        assertNotNull(r);
        assertEquals("/api/auth/login", r.getPath());
        assertTrue(r.getBody().readUtf8().contains("@len123"));
        await(() -> a.findViewById(R.id.btn_login).isEnabled());
    }

    @Test
    public void duplicateUsernameKeepsDialogOpenAndSuccessfulRenameUpdatesStoredHandle()
            throws Exception {
        PersonalProfileActivity a = open(PersonalProfileActivity.class);
        await(() -> "len123".equals(ProfileStore.prefs(a).getString("username", "")));
        a.findViewById(R.id.btn_follow_user).performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        AlertDialog dialog = (AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        EditText input = find(dialog.getWindow().getDecorView(), EditText.class, null);
        assertNotNull(input);
        input.setText("@Taken123");
        dialog.getButton(-1).performClick();
        await(() -> input.getError() != null);
        assertTrue(dialog.isShowing());
        input.setText("@NewLen123");
        dialog.getButton(-1).performClick();
        await(() -> !dialog.isShowing());
        assertEquals("newlen123", ProfileStore.prefs(a).getString("username", ""));
    }

    @Test
    public void mentionLinkUsesStoredUserIdAndComposerOpensSelectionMode() {
        TextComposerActivity a = open(TextComposerActivity.class);
        CommunityPost post =
                new Gson()
                        .fromJson(
                                "{\"title\":\"Xin chào\",\"content\":\"🎓"
                                    + " @old_name\",\"mentions\":[{\"user_id\":42,\"username\":\"old_name\",\"field\":\"content\",\"start_index\":3,\"end_index\":12}]}",
                                CommunityPost.class);
        TextView text = new TextView(a);
        MentionText.bind(text, post);
        ClickableSpan[] spans =
                ((Spanned) text.getText()).getSpans(0, text.length(), ClickableSpan.class);
        assertEquals(1, spans.length);
        spans[0].onClick(text);
        Intent opened = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(PublicProfileActivity.class.getName(), opened.getComponent().getClassName());
        assertEquals("42", opened.getStringExtra("user_id"));
        a.findViewById(R.id.btn_composer_mention).performClick();
        Intent picker = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(UserDirectoryActivity.class.getName(), picker.getComponent().getClassName());
        assertTrue(picker.getBooleanExtra("select_username", false));
    }

    @Test
    public void searchResultOpensTheCorrectPublicProfile() throws Exception {
        UserDirectoryActivity a = open(UserDirectoryActivity.class);
        EditText query = find(a.getWindow().getDecorView(), EditText.class, null);
        query.setText("@len");
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
        await(
                () ->
                        find(
                                        a.getWindow().getDecorView(),
                                        TextView.class,
                                        UsernameText.name("Lên", "len123"))
                                != null);
        clickRow(
                find(
                        a.getWindow().getDecorView(),
                        TextView.class,
                        UsernameText.name("Lên", "len123")));
        Intent opened = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(PublicProfileActivity.class.getName(), opened.getComponent().getClassName());
        assertEquals("42", opened.getStringExtra("user_id"));
    }

    @Test
    public void messagesLoadApiConversationsAndOpenTheCorrectId() throws Exception {
        MessagesActivity a = open(MessagesActivity.class);
        await(() -> find(a.getWindow().getDecorView(), TextView.class, "Lên") != null);
        clickRow(find(a.getWindow().getDecorView(), TextView.class, "Lên"));
        Intent opened = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(ChatDetailActivity.class.getName(), opened.getComponent().getClassName());
        assertEquals("11", opened.getStringExtra("conversation_id"));
    }
}
