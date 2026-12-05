package com.example.myapplication;

import static org.junit.Assert.*;

import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.google.android.material.imageview.ShapeableImageView;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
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
import org.robolectric.shadows.ShadowDialog;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w393dp-h852dp-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class HomeMentorsUiTest {
    private MockWebServer server;
    private Retrofit original;
    private Field api;
    private volatile int mode;
    private volatile String mentorPath = "";
    private final List<ActivityController<?>> controllers = new ArrayList<>();
    private static final String MENTOR = "{\"id\":9,\"full_name\":\"Mentor Alice\",\"username\":\"alice\",\"university\":\"UIT\",\"bio\":\"Góp ý CV và bài luận\",\"role\":\"mentor\",\"is_mentor\":true,\"scholarship_id\":55,\"scholarship_name\":\"Research Scholarship\",\"avg_rating\":\"4.8\",\"total_reviews\":26,\"can_apply_for_mentoring\":true}";

    @Before public void setup() throws Exception {
        server = new MockWebServer();
        server.setDispatcher(new Dispatcher() {
            @Override public MockResponse dispatch(RecordedRequest request) {
                String path = request.getPath();
                if (path.startsWith("/api/scholarships/featured"))
                    return json("{\"success\":true,\"data\":[{\"id\":55,\"title\":\"Admin choice\",\"deadline\":\"2099-01-01\"}]}");
                if (path.startsWith("/api/mentors/9"))
                    return json("{\"success\":true,\"data\":{\"mentor\":" + MENTOR + ",\"reviews\":[]}}");
                if (path.startsWith("/api/mentors?")) {
                    mentorPath = path;
                    if (mode == 2) return json("{\"success\":false,\"message\":\"Không tải được mentor\"}").setResponseCode(503);
                    String rows = mode == 1 ? "" : mode == 3 ? MENTOR : MENTOR + ",{\"id\":11,\"full_name\":\"Mentor Bob\",\"username\":\"bob\",\"university\":\"HCMUS\",\"scholarship_id\":55,\"avg_rating\":\"4.5\",\"total_reviews\":10,\"role\":\"mentor\",\"is_mentor\":true}";
                    return json("{\"success\":true,\"totalPages\":1,\"featured_criteria\":{\"minimum_reviews\":5,\"active_scholarship_required\":true},\"data\":[" + rows + "]}");
                }
                if (path.startsWith("/api/scholarships?"))
                    return json("{\"success\":true,\"totalPages\":1,\"data\":[{\"id\":55,\"title\":\"Research Scholarship\",\"country\":\"Japan\",\"study_levels\":[\"master\"]}]}");
                return json("{\"success\":true,\"data\":[]}");
            }
        });
        server.start();
        api = ApiClient.class.getDeclaredField("retrofit");
        api.setAccessible(true);
        original = (Retrofit) api.get(null);
        api.set(null, new Retrofit.Builder().baseUrl(server.url("/"))
                .callbackExecutor(command -> new android.os.Handler(Looper.getMainLooper()).post(command))
                .addConverterFactory(GsonConverterFactory.create()).build());
    }

    private MockResponse json(String body) {
        return new MockResponse().setHeader("Content-Type", "application/json").setBody(body);
    }

    @After public void cleanup() throws Exception {
        for (int i = controllers.size() - 1; i >= 0; i--) controllers.get(i).pause().stop().destroy();
        api.set(null, original);
        server.shutdown();
    }

    private void await(BooleanSupplier ready) throws Exception {
        long until = System.nanoTime() + 10_000_000_000L;
        while (!ready.getAsBoolean() && System.nanoTime() < until) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue("API result did not reach UI", ready.getAsBoolean());
    }

    private HomeActivity home() {
        ActivityController<HomeActivity> c = Robolectric.buildActivity(HomeActivity.class).setup();
        controllers.add(c);
        HomeActivity home = c.get();
        View root = home.findViewById(R.id.main);
        root.measure(View.MeasureSpec.makeMeasureSpec(393, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(852, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 393, 852);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        return home;
    }

    private RecyclerView list(HomeActivity home, int id) { return home.findViewById(id); }
    @SuppressWarnings({"rawtypes", "unchecked"})
    static View card(RecyclerView list, int position) {
        RecyclerView.Adapter adapter = list.getAdapter();
        RecyclerView.ViewHolder holder = adapter.createViewHolder(list, adapter.getItemViewType(position));
        adapter.bindViewHolder(holder, position);
        return holder.itemView;
    }

    @Test public void liveMentorsFillCardsAndLastCardOpensDirectory() throws Exception {
        HomeActivity home = home();
        RecyclerView list = list(home,R.id.recycler_home_mentors);
        await(() -> list.getAdapter().getItemCount()==3);
        View first=card(list,0);
        assertTrue(((TextView)first.findViewById(R.id.home_mentor_name)).getText().toString().contains("Mentor Alice"));
        assertTrue(first.findViewById(R.id.home_mentor_avatar) instanceof ShapeableImageView);
        assertTrue(mentorPath.contains("featured=true")&&mentorPath.contains("limit=5"));
        first.performClick();
        Intent detail=Shadows.shadowOf(home).getNextStartedActivity();
        assertEquals(MentorDetailActivity.class.getName(),detail.getComponent().getClassName());
        assertEquals("9",detail.getStringExtra("mentor_id"));
        list.scrollToPosition(2);Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertNull(Shadows.shadowOf(home).getNextStartedActivity());
        card(list,2).performClick();
        assertEquals(MentorDirectoryActivity.class.getName(),Shadows.shadowOf(home).getNextStartedActivity().getComponent().getClassName());
    }
    @Test public void emptyAndSingleResultsKeepOnlyRealCardsPlusSeeAll() throws Exception {
        mode=1;HomeActivity home=home();RecyclerView list=list(home,R.id.recycler_home_mentors);
        await(()->((TextView)home.findViewById(R.id.tv_home_mentor_state)).getText().toString().equals(home.getString(R.string.home_mentors_empty)));
        assertEquals(1,list.getAdapter().getItemCount());
        mode=3;controllers.get(0).pause().resume();
        await(()->list.getAdapter().getItemCount()==2);
    }
    @Test public void failureCanRetryWithoutBreakingScholarships() throws Exception {
        mode=2;HomeActivity home=home();TextView retry=home.findViewById(R.id.tv_view_all_mentors);
        await(()->retry.getVisibility()==View.VISIBLE);
        await(()->list(home,R.id.recycler_home_scholarships).getAdapter().getItemCount()==2);
        mode=0;retry.performClick();
        await(()->list(home,R.id.recycler_home_mentors).getAdapter().getItemCount()==3);
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    @Test public void bannerContainsOnlyAdminSelectedRecordsAndOpensDetail() throws Exception {
        HomeActivity home=home();ViewPager2 pager=home.findViewById(R.id.view_pager_banners);
        await(()->pager.getAdapter()!=null&&pager.getAdapter().getItemCount()==1);
        RecyclerView list=(RecyclerView)pager.getChildAt(0);RecyclerView.Adapter adapter=pager.getAdapter();
        RecyclerView.ViewHolder holder=adapter.createViewHolder(list,0);adapter.bindViewHolder(holder,0);
        holder.itemView.findViewById(R.id.btn_slider_cta).performClick();
        Intent detail=Shadows.shadowOf(home).getNextStartedActivity();
        assertEquals(ScholarshipDetailActivity.class.getName(),detail.getComponent().getClassName());
        assertEquals("55",detail.getStringExtra(ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_ID));
    }
    @Test public void sectionsCapAtFiveAndOnlySixthCardNavigates() {
        HomeActivity home=home();RecyclerView list=list(home,R.id.recycler_home_scholarships);
        List<Integer> values=java.util.Arrays.asList(1,2,3,4,5,6,7);
        HomeSectionAdapter<Integer> adapter=new HomeSectionAdapter<>(values,R.layout.item_home_scholarship,R.string.home_see_all_scholarships,(v,n)->{},()->home.startActivity(new Intent(home,ScholarshipDiscoveryActivity.class)));
        list.setAdapter(adapter);assertEquals(6,adapter.getItemCount());
        list.scrollToPosition(5);Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertNull(Shadows.shadowOf(home).getNextStartedActivity());
        card(list,5).performClick();
        assertEquals(ScholarshipDiscoveryActivity.class.getName(),Shadows.shadowOf(home).getNextStartedActivity().getComponent().getClassName());
    }

    @Test public void globalMentorProfileResolvesBackendServiceBeforeRegistration() throws Exception {
        ActivityController<MentorDetailActivity> c = Robolectric.buildActivity(MentorDetailActivity.class,
                new Intent().putExtra("mentor_id", "9")).setup();
        controllers.add(c);
        MentorDetailActivity detail = c.get();
        assertFalse(detail.isFinishing());
        await(() -> detail.findViewById(R.id.btn_register_mentee).isEnabled());
        detail.findViewById(R.id.btn_register_mentee).performClick();
        Intent apply = Shadows.shadowOf(detail).getNextStartedActivity();
        assertEquals(MenteeRegistrationActivity.class.getName(), apply.getComponent().getClassName());
        assertEquals("9", apply.getStringExtra("mentor_id"));
        assertEquals("55", apply.getStringExtra("scholarship_id"));
        assertEquals("Research Scholarship", apply.getStringExtra("scholarship_title"));
    }

    @Test public void directoryLoadsGloballyThenFiltersAndResetsScholarship() throws Exception {
        ActivityController<MentorDirectoryActivity> c = Robolectric.buildActivity(MentorDirectoryActivity.class).setup();
        controllers.add(c);
        MentorDirectoryActivity directory = c.get();
        await(() -> mentorPath.contains("limit=20"));
        assertFalse(mentorPath.contains("scholarship_id="));
        directory.findViewById(R.id.tv_scholarship_ranking_title).performClick();
        await(() -> ShadowDialog.getLatestDialog() != null && ShadowDialog.getLatestDialog().isShowing());
        AlertDialog picker = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals("Tất cả học bổng", picker.getListView().getAdapter().getItem(0));
        picker.getListView().performItemClick(null, 1, 1);
        await(() -> mentorPath.contains("scholarship_id=55"));
        directory.findViewById(R.id.btn_reset_scholarship).performClick();
        await(() -> !mentorPath.contains("scholarship_id="));
    }
}
