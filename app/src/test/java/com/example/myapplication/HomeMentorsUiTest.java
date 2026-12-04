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
    private static final String MENTOR = "{\"id\":9,\"full_name\":\"Mentor Alice\",\"username\":\"alice\",\"university\":\"UIT\",\"bio\":\"Góp ý CV và bài luận\",\"role\":\"mentor\",\"is_mentor\":true,\"scholarship_id\":55,\"scholarship_name\":\"Research Scholarship\",\"can_apply_for_mentoring\":true}";

    @Before public void setup() throws Exception {
        server = new MockWebServer();
        server.setDispatcher(new Dispatcher() {
            @Override public MockResponse dispatch(RecordedRequest request) {
                String path = request.getPath();
                if (path.startsWith("/api/mentors/9"))
                    return json("{\"success\":true,\"data\":{\"mentor\":" + MENTOR + ",\"reviews\":[]}}");
                if (path.startsWith("/api/mentors?")) {
                    mentorPath = path;
                    if (mode == 2) return json("{\"success\":false,\"message\":\"Không tải được mentor\"}").setResponseCode(503);
                    String rows = mode == 1 ? "" : mode == 3 ? MENTOR : MENTOR + ",{\"id\":11,\"full_name\":\"Mentor Bob\",\"username\":\"bob\",\"university\":\"HCMUS\",\"role\":\"mentor\",\"is_mentor\":true}";
                    return json("{\"success\":true,\"totalPages\":1,\"data\":[" + rows + "]}");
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

    @Test public void liveMentorsFillExistingCardsAndOpenProfileAndDirectory() throws Exception {
        HomeActivity home = home();
        await(() -> home.findViewById(R.id.card_mentor_2).getVisibility() == View.VISIBLE);
        assertTrue(((TextView) home.findViewById(R.id.home_mentor_name_a)).getText().toString().contains("Mentor Alice"));
        assertEquals("UIT", ((TextView) home.findViewById(R.id.home_mentor_subtitle_a)).getText().toString());
        assertTrue(home.findViewById(R.id.home_mentor_avatar_a) instanceof ShapeableImageView);
        assertTrue(mentorPath.contains("limit=2"));
        assertFalse(mentorPath.contains("scholarship_id="));
        home.findViewById(R.id.card_mentor_1).performClick();
        Intent detail = Shadows.shadowOf(home).getNextStartedActivity();
        assertEquals(MentorDetailActivity.class.getName(), detail.getComponent().getClassName());
        assertEquals("9", detail.getStringExtra("mentor_id"));
        home.findViewById(R.id.tv_view_all_mentors).performClick();
        assertEquals(MentorDirectoryActivity.class.getName(), Shadows.shadowOf(home).getNextStartedActivity().getComponent().getClassName());
    }

    @Test public void emptyAndSingleMentorResultsNeverShowSampleCards() throws Exception {
        mode = 1;
        HomeActivity home = home();
        TextView state = home.findViewById(R.id.tv_home_mentor_state);
        await(() -> state.getText().toString().equals(home.getString(R.string.home_mentors_empty)));
        assertEquals(View.GONE, home.findViewById(R.id.card_mentor_1).getVisibility());
        assertEquals(View.GONE, home.findViewById(R.id.card_mentor_2).getVisibility());
        mode = 3;
        controllers.get(0).pause().resume();
        await(() -> home.findViewById(R.id.card_mentor_1).getVisibility() == View.VISIBLE);
        assertEquals(View.GONE, home.findViewById(R.id.card_mentor_2).getVisibility());
    }

    @Test public void mentorFailureCanRetryWithoutBreakingScholarshipCards() throws Exception {
        mode = 2;
        HomeActivity home = home();
        TextView all = home.findViewById(R.id.tv_view_all_mentors);
        await(() -> all.getText().toString().equals(home.getString(R.string.home_mentors_retry)));
        await(() -> home.findViewById(R.id.card_scholarship_1).getVisibility() == View.VISIBLE);
        assertEquals(View.GONE, home.findViewById(R.id.card_mentor_1).getVisibility());
        mode = 0;
        all.performClick();
        await(() -> home.findViewById(R.id.card_mentor_2).getVisibility() == View.VISIBLE);
        assertEquals(View.GONE, home.findViewById(R.id.tv_home_mentor_state).getVisibility());
    }

    @Test public void allThreeBannerActionsOpenTheirMatchingFeature() throws Exception {
        HomeActivity home = home();
        ViewPager2 pager = home.findViewById(R.id.view_pager_banners);
        RecyclerView list = (RecyclerView) pager.getChildAt(0);
        for (int i = 0; i < 3; i++) {
            final int position = i;
            pager.setCurrentItem(i, false);
            View root = home.findViewById(R.id.main);
            root.requestLayout();
            root.measure(View.MeasureSpec.makeMeasureSpec(393, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(852, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 393, 852);
            await(() -> list.findViewHolderForAdapterPosition(position) != null);
            list.findViewHolderForAdapterPosition(i).itemView.findViewById(R.id.btn_slider_cta).performClick();
            Class<?> expected = i == 2 ? MentorDirectoryActivity.class : ScholarshipDiscoveryActivity.class;
            assertEquals(expected.getName(), Shadows.shadowOf(home).getNextStartedActivity().getComponent().getClassName());
        }
        list.findViewHolderForAdapterPosition(2).itemView.performClick();
        assertEquals(MentorDirectoryActivity.class.getName(), Shadows.shadowOf(home).getNextStartedActivity().getComponent().getClassName());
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
