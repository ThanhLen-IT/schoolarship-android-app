package com.example.myapplication;

import static org.junit.Assert.*;
import android.content.*;
import android.net.Uri;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.android.controller.ActivityController;
import okhttp3.mockwebserver.*;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import java.lang.reflect.Field;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
@LooperMode(LooperMode.Mode.PAUSED)
public class PostComposerUiTest {
    private MockWebServer server;
    private Retrofit original;
    private Field field;
    private ActivityController<CreatePostActivity> controller;
    private volatile String body, type;
    private volatile int calls;
    private volatile boolean fail;
    @Before public void setup() throws Exception {
        new TokenManager(RuntimeEnvironment.getApplication()).saveToken("post-fixture-token");
        server = new MockWebServer();
        server.setDispatcher(new Dispatcher() {
            public MockResponse dispatch(RecordedRequest request) {
                calls++; body = request.getBody().readUtf8(); type = request.getHeader("Content-Type");
                return new MockResponse().setResponseCode(fail ? 503 : 201).setHeader("Content-Type", "application/json")
                    .setBody(fail ? "{\"success\":false,\"message\":\"Tạm lỗi\"}" : "{\"success\":true,\"data\":{\"id\":12,\"moderation_status\":\"pending\"}}");
            }
        });
        server.start();field = ApiClient.class.getDeclaredField("retrofit");field.setAccessible(true);original=(Retrofit)field.get(null);
        field.set(null,new Retrofit.Builder().baseUrl(server.url("/"))
            .callbackExecutor(r -> new android.os.Handler(Looper.getMainLooper()).post(r))
            .addConverterFactory(GsonConverterFactory.create()).build());
    }
    @After public void cleanup() throws Exception {
        if(controller!=null)controller.pause().stop().destroy();
        field.set(null,original);server.shutdown();
    }
    private CreatePostActivity open() {
        controller=Robolectric.buildActivity(CreatePostActivity.class).setup();return controller.get();
    }
    private void await(BooleanSupplier done) throws Exception {
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
        while(!done.getAsBoolean() && System.nanoTime()<end){Shadows.shadowOf(Looper.getMainLooper()).idle();Thread.sleep(10);}
        assertTrue("UI timed out",done.getAsBoolean());
    }
    @Test public void typesInlineAndPublicIsFixedThenTextOnlyUsesJson() throws Exception {
        CreatePostActivity a=open();EditText input=a.findViewById(R.id.et_post_content);
        input.performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(input.isFocusableInTouchMode());assertTrue(input.hasFocus());
        assertNull(Shadows.shadowOf(a).getNextStartedActivity());
        assertFalse(a.findViewById(R.id.chip_audience).hasOnClickListeners());
        assertFalse(a.findViewById(R.id.chip_audience).isClickable());
        input.setText("Dòng đầu\nNội dung chia sẻ @len123");
        a.findViewById(R.id.btn_publish_post).performClick();await(a::isFinishing);
        org.json.JSONObject json=new org.json.JSONObject(body);
        assertEquals("Dòng đầu",json.getString("title"));
        assertEquals("Dòng đầu\nNội dung chia sẻ @len123",json.getString("content"));
        assertTrue(type.startsWith("application/json"));assertFalse(body.contains("image_url"));
    }
    @Test public void choosesDeviceImageAndRetainsDraftWhenMultipartSubmissionFails() throws Exception {
        CreatePostActivity a=open();EditText input=a.findViewById(R.id.et_post_content);
        input.setText("Chia sẻ ảnh thật");
        a.findViewById(R.id.btn_add_post_image).performClick();
        org.robolectric.shadows.ShadowActivity.IntentForResult picker=Shadows.shadowOf(a).getNextStartedActivityForResult();
        assertEquals(Intent.ACTION_OPEN_DOCUMENT,picker.intent.getAction());
        java.io.File photo=java.io.File.createTempFile("post-", ".png", a.getCacheDir());
        android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(4,4,android.graphics.Bitmap.Config.ARGB_8888);
        try(java.io.FileOutputStream out=new java.io.FileOutputStream(photo)){bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}bitmap.recycle();
        Shadows.shadowOf(a).receiveResult(picker.intent,android.app.Activity.RESULT_OK,new Intent().setData(Uri.fromFile(photo)));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(View.VISIBLE,a.findViewById(R.id.iv_selected_media_preview).getVisibility());
        fail=true;a.findViewById(R.id.btn_publish_post).performClick();
        a.findViewById(R.id.btn_publish_post).performClick();
        await(()->calls==1 && a.findViewById(R.id.btn_publish_post).isEnabled());
        assertFalse(a.isFinishing());assertEquals("Chia sẻ ảnh thật",input.getText().toString());
        assertEquals(View.VISIBLE,a.findViewById(R.id.iv_selected_media_preview).getVisibility());
        assertTrue(type.startsWith("multipart/form-data"));assertTrue(body.contains("name=\"image\""));
        assertFalse(body.contains("image_url"));
        fail=false;a.findViewById(R.id.btn_publish_post).performClick();await(a::isFinishing);
        assertEquals(2,calls);photo.delete();
    }
    @Test public void rotationRetainsTextAndChosenImageDraft() throws Exception {
        CreatePostActivity a=open();((EditText)a.findViewById(R.id.et_post_content)).setText("Nháp chưa gửi");
        android.os.Bundle state=new android.os.Bundle();
        controller.saveInstanceState(state).pause().stop().destroy();
        controller=Robolectric.buildActivity(CreatePostActivity.class).create(state).start().restoreInstanceState(state).resume().visible();
        assertEquals("Nháp chưa gửi",((EditText)controller.get().findViewById(R.id.et_post_content)).getText().toString());
        assertEquals(0,calls);
    }
}
