package com.example.myapplication;

import static org.junit.Assert.*;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.JsonParser;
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
public class MobileCompletionUiTest {
    private MockWebServer server;
    private Field field;
    private Retrofit original;
    private ActivityController<?> controller;
    private volatile boolean following, bookmarkFailure;
    private volatile int follows, saves, comments;
    private volatile String registration;
    private MockResponse json(String body) { return new MockResponse().setHeader("Content-Type","application/json").setBody(body); }
    @Before public void setup() throws Exception {
        TokenManager manager = new TokenManager(RuntimeEnvironment.getApplication());
        manager.saveToken("mobile-test-token"); manager.saveUser("mobile@test.local","Viewer");
        ProfileStore.prefs(RuntimeEnvironment.getApplication()).edit().putString("id","42").apply();
        server=new MockWebServer(); server.setDispatcher(new Dispatcher() {
            @Override public MockResponse dispatch(RecordedRequest r) {
                String p=r.getPath(), method=r.getMethod();
                if(p.startsWith("/api/users/7/follow")) { follows++; following="PUT".equals(method); return json("{\"success\":true}"); }
                if(p.startsWith("/api/users/7/public")) return json("{\"success\":true,\"data\":{\"id\":7,\"full_name\":\"Mentor\",\"username\":\"mentor7\",\"is_following\":"+following+",\"follower_count\":"+(following?1:0)+",\"following_count\":3}}");
                if(p.startsWith("/api/posts/12/bookmark")) { saves++; return bookmarkFailure?json("{\"success\":false,\"message\":\"Lỗi lưu\"}").setResponseCode(503):json("{\"success\":true}"); }
                if(p.startsWith("/api/posts/bookmarks")) return json("{\"success\":true,\"total\":1,\"totalPages\":1,\"data\":[{\"id\":12,\"title\":\"Saved post\",\"author_name\":\"Author\",\"is_saved\":true}]}");
                if(p.startsWith("/api/users/saved")) return json("{\"success\":true,\"data\":[]}");
                if(p.startsWith("/api/scholarships/9/comments")) {
                    if("POST".equals(method)) { comments++; assertTrue(r.getBody().readUtf8().contains("Question")); return json("{\"success\":true,\"data\":{\"id\":1}}").setResponseCode(201); }
                    return json("{\"success\":true,\"total\":"+comments+",\"totalPages\":1,\"data\":[]}");
                }
                if(p.startsWith("/api/auth/register")) { registration=r.getBody().readUtf8(); return json("{\"success\":false,\"message\":\"Fixture rejection\"}").setResponseCode(400); }
                return json("{\"success\":true,\"data\":[]}");
            }
        }); server.start();
        field=ApiClient.class.getDeclaredField("retrofit");field.setAccessible(true);original=(Retrofit)field.get(null);
        field.set(null,new Retrofit.Builder().baseUrl(server.url("/"))
            .callbackExecutor(r->new android.os.Handler(Looper.getMainLooper()).post(r))
            .addConverterFactory(GsonConverterFactory.create()).build());
    }
    @After public void cleanup() throws Exception {
        if(controller!=null)controller.pause().stop().destroy();
        field.set(null,original); server.shutdown();
    }
    private void await(BooleanSupplier done) throws Exception {
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
        while(!done.getAsBoolean()&&System.nanoTime()<end) { Shadows.shadowOf(Looper.getMainLooper()).idle();Thread.sleep(10); }
        assertTrue("UI did not finish",done.getAsBoolean());
    }
    private <T extends android.app.Activity> T open(Class<T> type, Intent intent) {
        ActivityController<T> c=Robolectric.buildActivity(type,intent).setup();controller=c;return c.get();
    }
    @Test public void originalFollowButtonPersistsAndReloadsServerState() throws Exception {
        PublicProfileActivity a=open(PublicProfileActivity.class,new Intent().putExtra("user_id","7"));
        Button button=a.findViewById(R.id.btn_follow_user);
        await(()->button.getVisibility()==View.VISIBLE&&"Theo dõi".contentEquals(button.getText()));
        button.performClick(); await(()->follows==1&&"Bỏ theo dõi".contentEquals(button.getText()));
        assertEquals("1 người theo dõi",((TextView)a.findViewById(R.id.tv_profile_followers)).getText().toString());
        button.performClick(); await(()->follows==2&&"Theo dõi".contentEquals(button.getText()));
    }
    @Test public void bookmarkUsesExistingButtonAndDoesNotChangeStateWhenServerRejects() throws Exception {
        SavedScholarshipsActivity a=open(SavedScholarshipsActivity.class,new Intent());
        CommunityPost post=new com.google.gson.Gson().fromJson("{\"id\":12,\"title\":\"Title\",\"is_saved\":false}",CommunityPost.class);
        CommunityPostAdapter adapter=new CommunityPostAdapter(java.util.Collections.singletonList(post));
        View row=a.getLayoutInflater().inflate(R.layout.item_community_post,null,false);
        CommunityPostAdapter.ViewHolder holder=new CommunityPostAdapter.ViewHolder(row);adapter.onBindViewHolder(holder,0);
        bookmarkFailure=true; holder.btnBookmark.performClick();await(()->saves==1&&holder.btnBookmark.isEnabled());assertFalse(post.isSaved());
        bookmarkFailure=false;holder.btnBookmark.performClick();await(()->saves==2&&post.isSaved());
    }
    @Test public void existingSavedPostsTabLoadsApiAndCardOpensRealPost() throws Exception {
        SavedScholarshipsActivity a=open(SavedScholarshipsActivity.class,new Intent());
        await(()->a.findViewById(R.id.layout_empty_saved).getVisibility()==View.VISIBLE);
        a.findViewById(R.id.chip_bookmarked_posts).performClick();
        RecyclerView list=a.findViewById(R.id.recycler_saved_scholarships);
        await(()->list.getAdapter() instanceof BookmarkedPostAdapter&&list.getAdapter().getItemCount()==1);
        assertEquals(View.GONE,a.findViewById(R.id.layout_empty_saved).getVisibility());
        BookmarkedPostAdapter adapter=(BookmarkedPostAdapter)list.getAdapter();
        BookmarkedPostAdapter.ViewHolder holder=adapter.onCreateViewHolder(list,0);adapter.onBindViewHolder(holder,0);
        holder.itemView.performClick();Intent started=Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(PostDetailActivity.class.getName(),started.getComponent().getClassName());assertEquals("12",started.getStringExtra("post_id"));
    }
    @Test public void originalScholarshipCommentSheetPostsToScholarshipEndpoint() throws Exception {
        SavedScholarshipsActivity a=open(SavedScholarshipsActivity.class,new Intent());
        CommentsBottomSheet.showScholarship(a,"9");
        com.google.android.material.bottomsheet.BottomSheetDialog dialog=(com.google.android.material.bottomsheet.BottomSheetDialog)org.robolectric.shadows.ShadowDialog.getLatestDialog();
        View send=dialog.findViewById(R.id.btn_send_comment);await(send::isEnabled);
        ((EditText)dialog.findViewById(R.id.et_comment_input)).setText("Question");send.performClick();await(()->comments==1&&send.isEnabled());
        assertEquals("",((EditText)dialog.findViewById(R.id.et_comment_input)).getText().toString());
    }
    @Test public void signupOriginalContactFieldsAreEnabledAndSentInTheSameRegistrationRequest() throws Exception {
        SignUpActivity a=open(SignUpActivity.class,new Intent());
        assertTrue(a.findViewById(R.id.et_phone).isEnabled());assertTrue(a.findViewById(R.id.et_birth_date).isEnabled());
        ((EditText)a.findViewById(R.id.et_full_name)).setText("Student");
        ((EditText)a.findViewById(R.id.et_email)).setText("student@example.org");
        ((EditText)a.findViewById(R.id.et_signup_username)).setText("student123");
        ((EditText)a.findViewById(R.id.et_password)).setText("ValidPassword123");
        ((EditText)a.findViewById(R.id.et_phone)).setText("+84912345678");
        ((EditText)a.findViewById(R.id.et_birth_date)).setText("02/01/2005");
        a.findViewById(R.id.btn_register).performClick();await(()->registration!=null);
        com.google.gson.JsonObject body=JsonParser.parseString(registration).getAsJsonObject();
        assertEquals("+84912345678",body.get("phone").getAsString());assertEquals("2005-01-02",body.get("birth_date").getAsString());
    }
    @Test public void profileWriteResponseDoesNotErasePreviouslyLoadedSocialCounts() {
        android.content.Context context=RuntimeEnvironment.getApplication();
        com.google.gson.Gson gson=new com.google.gson.Gson();
        ProfileStore.save(context,gson.fromJson("{\"id\":42,\"follower_count\":5,\"following_count\":3,\"post_count\":2}",UserProfile.class));
        ProfileStore.save(context,gson.fromJson("{\"id\":42,\"full_name\":\"Updated\",\"experience_role\":\"Intern\"}",UserProfile.class));
        assertEquals(5,ProfileStore.prefs(context).getInt("followers",-1));
        assertEquals(3,ProfileStore.prefs(context).getInt("following",-1));
        assertEquals(2,ProfileStore.prefs(context).getInt("posts",-1));
        assertEquals("Intern",ProfileStore.prefs(context).getString("experience_role",""));
    }

}
