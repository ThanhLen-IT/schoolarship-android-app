package com.example.myapplication;

import static org.junit.Assert.*;

import android.content.Intent;
import android.os.Looper;
import android.widget.EditText;

import okhttp3.mockwebserver.*;

import org.json.JSONObject;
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
public class SignUpUsernameUiTest {
    private MockWebServer server;
    private Retrofit original;
    private Field apiField;
    private ActivityController<SignUpActivity> controller;
    private final List<RecordedRequest> requests = Collections.synchronizedList(new ArrayList<>());
    private volatile boolean duplicate;

    @Before
    public void setup() throws Exception {
        new TokenManager(RuntimeEnvironment.getApplication()).clear();
        server = new MockWebServer();
        server.setDispatcher(
                new Dispatcher() {
                    @Override
                    public MockResponse dispatch(RecordedRequest r) {
                        requests.add(r);
                        if (!r.getPath().equals("/api/auth/register"))
                            return new MockResponse().setResponseCode(404);
                        return new MockResponse()
                                .setHeader("Content-Type", "application/json")
                                .setResponseCode(duplicate ? 409 : 201)
                                .setBody(
                                        duplicate
                                                ? "{\"success\":false,\"message\":\"Username này đã"
                                                      + " được sử dụng!\"}"
                                                : "{\"success\":true,\"data\":{\"token\":\"signup-fixture-token\",\"user\":{\"id\":99,\"email\":\"new@fixture.invalid\",\"username\":\"newlen123\",\"full_name\":\"New"
                                                      + " User\",\"role\":\"user\"}}}");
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
        if (controller != null) controller.pause().stop().destroy();
        new TokenManager(RuntimeEnvironment.getApplication()).clear();
        ProfileStore.prefs(RuntimeEnvironment.getApplication()).edit().clear().commit();
        apiField.set(null, original);
        server.shutdown();
    }

    private SignUpActivity open() {
        controller = Robolectric.buildActivity(SignUpActivity.class).setup();
        SignUpActivity a = controller.get();
        ((EditText) a.findViewById(R.id.et_full_name)).setText("New User");
        ((EditText) a.findViewById(R.id.et_email)).setText("new@fixture.invalid");
        ((EditText) a.findViewById(R.id.et_password)).setText("NewPassword123!");
        return a;
    }

    private void await(BooleanSupplier condition) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!condition.getAsBoolean() && System.nanoTime() < end) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
        assertTrue("UI did not receive fixture response", condition.getAsBoolean());
    }

    @Test
    public void missingOrInvalidUsernameIsRejectedBeforeApi() {
        SignUpActivity a = open();
        EditText field = a.findViewById(R.id.et_signup_username);
        assertNotNull(field);
        for (String value : new String[] {"", "@ab", "bad name", "@bad-handle"}) {
            field.setText(value);
            a.findViewById(R.id.btn_register).performClick();
            assertNotNull(field.getError());
            assertTrue(requests.isEmpty());
            assertTrue(a.findViewById(R.id.btn_register).isEnabled());
        }
    }

    private void submitAndCheck() throws Exception {
        SignUpActivity a = open();
        ((EditText) a.findViewById(R.id.et_signup_username)).setText(" @NewLen123 ");
        a.findViewById(R.id.btn_register).performClick();
        await(() -> "signup-fixture-token".equals(new TokenManager(a).getToken()));
        assertEquals(1, requests.size());
        JSONObject body = new JSONObject(requests.get(0).getBody().readUtf8());
        assertEquals("newlen123", body.getString("username"));
        assertEquals("new@fixture.invalid", body.getString("email"));
        Intent next = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(
                RegistrationSuccessActivity.class.getName(), next.getComponent().getClassName());
    }

    @Test
    public void normalizedUsernameIsSentAndSuccessfulSignupKeepsIt() throws Exception {
        submitAndCheck();
    }

    @Test
    @Config(qualifiers = "w852dp-h393dp-land-mdpi")
    public void landscapeAlsoCollectsAndSendsUsername() throws Exception {
        submitAndCheck();
    }

    @Test
    public void duplicateUsernameKeepsFormAndDoesNotCreateSession() throws Exception {
        duplicate = true;
        SignUpActivity a = open();
        EditText field = a.findViewById(R.id.et_signup_username);
        field.setText("taken_handle");
        a.findViewById(R.id.btn_register).performClick();
        await(() -> requests.size() == 1 && a.findViewById(R.id.btn_register).isEnabled());
        assertNull(new TokenManager(a).getToken());
        assertEquals("taken_handle", field.getText().toString());
        assertFalse(a.isFinishing());
    }
}
