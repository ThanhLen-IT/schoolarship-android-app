package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import retrofit2.Call;

public class HomeActivity extends AppCompatActivity {
    private Call<ApiResponse<List<Scholarship>>> bannerRequest, scholarshipRequest;
    private Call<ApiResponse<List<UserProfile>>> mentorRequest;
    private boolean resumed;
    private RecyclerView scholarships, mentors;
    private ViewPager2 banners;
    private LinearLayout dots;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        findViewById(R.id.btn_notifications).setOnClickListener(v -> startActivity(new Intent(this, NotificationsActivity.class)));
        findViewById(R.id.btn_home_search).setOnClickListener(v -> startActivity(
                new Intent(this, ScholarshipDiscoveryActivity.class)
                        .putExtra(ScholarshipDiscoveryActivity.EXTRA_FOCUS_SEARCH, true)));
        scholarships = findViewById(R.id.recycler_home_scholarships);
        mentors = findViewById(R.id.recycler_home_mentors);
        for (RecyclerView list : new RecyclerView[]{scholarships, mentors}) {
            list.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
            list.setItemAnimator(null);
        }
        banners = findViewById(R.id.view_pager_banners);
        dots = findViewById(R.id.layout_pagination_dots);
        banners.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override public void onPageSelected(int position) { updateDots(position); }
        });
        renderScholarships(new ArrayList<>());
        renderMentors(new ArrayList<>());
        setupBottomNavigation();
        new NotificationBadge(this, R.id.btn_notifications);
        loadHome();
    }

    @Override protected void onResume() {
        super.onResume();
        if (resumed) loadHome();
        resumed = true;
    }

    private void loadHome() { loadBanners(); loadScholarships(); loadMentors(); }

    private List<Scholarship> activeScholarships(List<Scholarship> raw) {
        List<Scholarship> result = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        if (raw != null) for (Scholarship item : raw) {
            if (item != null && item.getId() != null && !item.isExpired() && ids.add(item.getId())) result.add(item);
            if (result.size() == 5) break;
        }
        return result;
    }

    private void loadBanners() {
        if (bannerRequest != null) bannerRequest.cancel();
        TextView state = findViewById(R.id.tv_home_banner_state);
        state.setVisibility(View.VISIBLE);
        state.setText(R.string.home_banners_loading);
        state.setOnClickListener(null);
        banners.setVisibility(View.GONE);
        dots.setVisibility(View.GONE);
        bannerRequest = ApiUi.request(this, ApiClient.getApiService().homeBanners(), response -> {
            List<Scholarship> items = activeScholarships(response.getData());
            state.setVisibility(View.GONE);
            banners.setAdapter(new HomeFeaturedAdapter(items, this::openScholarship));
            banners.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
            banners.setUserInputEnabled(items.size() > 1);
            dots.removeAllViews();
            for (int i = 0; i < items.size(); i++) {
                ImageView dot = new ImageView(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMargins(6, 0, 6, 0);
                dot.setLayoutParams(params);
                dots.addView(dot);
            }
            updateDots(0);
            dots.setVisibility(items.size() > 1 ? View.VISIBLE : View.GONE);
        }, message -> {
            state.setText(R.string.home_banners_retry);
            state.setOnClickListener(v -> loadBanners());
        });
    }

    private void updateDots(int selected) {
        for (int i = 0; i < dots.getChildCount(); i++) ((ImageView) dots.getChildAt(i)).setImageResource(
                i == selected ? android.R.drawable.presence_online : android.R.drawable.presence_invisible);
    }

    private void loadScholarships() {
        if (scholarshipRequest != null) scholarshipRequest.cancel();
        TextView state = findViewById(R.id.tv_home_scholarship_state);
        TextView retry = findViewById(R.id.tv_view_all_scholarships);
        state.setVisibility(View.VISIBLE);
        state.setText(R.string.home_scholarships_loading);
        retry.setVisibility(View.GONE);
        renderScholarships(new ArrayList<>());
        scholarshipRequest = ApiUi.request(this, ApiClient.getApiService().getScholarships(
                null, null, null, 1, 5, "deadline_asc", null, null, null, null), response -> {
            List<Scholarship> items = activeScholarships(response.getData());
            renderScholarships(items);
            state.setText(R.string.home_scholarships_empty);
            state.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        }, message -> {
            state.setText(message);
            retry.setText(R.string.home_mentors_retry);
            retry.setVisibility(View.VISIBLE);
            retry.setOnClickListener(v -> loadScholarships());
        });
    }

    private void renderScholarships(List<Scholarship> items) {
        scholarships.setAdapter(new HomeSectionAdapter<>(items, R.layout.item_home_scholarship,
                R.string.home_see_all_scholarships, (row, item) -> {
                    ((TextView) row.findViewById(R.id.home_scholarship_title)).setText(item.getTitle());
                    ((TextView) row.findViewById(R.id.home_scholarship_type)).setText(item.getFundingType());
                    ((TextView) row.findViewById(R.id.home_scholarship_deadline)).setText(item.getDeadlineLabel());
                    ((TextView) row.findViewById(R.id.home_scholarship_meta)).setText(item.getCountry() + " · " + item.getDegreeLevel());
                    ImageView image = row.findViewById(R.id.home_scholarship_image);
                    image.setContentDescription(item.getTitle());
                    RemoteImage.show(image, item.getImageUrl(), R.drawable.nen1);
                    row.setOnClickListener(v -> openScholarship(item));
                }, () -> startActivity(new Intent(this, ScholarshipDiscoveryActivity.class))));
    }

    private void openScholarship(Scholarship item) {
        startActivity(new Intent(this, ScholarshipDetailActivity.class)
                .putExtra(ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_ID, item.getId())
                .putExtra(ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_TITLE, item.getTitle())
                .putExtra(ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_CATEGORY, item.getDegreeLevel())
                .putExtra(ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_IMAGE, R.drawable.nen1));
    }

    private void loadMentors() {
        if (mentorRequest != null) mentorRequest.cancel();
        TextView state = findViewById(R.id.tv_home_mentor_state);
        TextView retry = findViewById(R.id.tv_view_all_mentors);
        state.setVisibility(View.VISIBLE);
        state.setText(R.string.home_mentors_loading);
        retry.setVisibility(View.GONE);
        renderMentors(new ArrayList<>());
        mentorRequest = ApiUi.request(this, ApiClient.getApiService().featuredMentors(true, 1, 5), response -> {
            MobileData.FeaturedMentorCriteria criteria = response.getFeaturedCriteria();
            if (criteria == null || criteria.minimum_reviews < 5 || !criteria.active_scholarship_required) {
                mentorError(state, retry, getString(R.string.home_banners_retry));
                return;
            }
            List<UserProfile> items = new ArrayList<>();
            Set<String> ids = new HashSet<>();
            if (response.getData() != null) for (UserProfile mentor : response.getData()) {
                if (mentor != null && mentor.getId() != null && mentor.getScholarshipId() != null
                        && mentor.getTotalReviews() >= criteria.minimum_reviews && ids.add(mentor.getId())) items.add(mentor);
                if (items.size() == 5) break;
            }
            renderMentors(items);
            state.setText(R.string.home_mentors_empty);
            state.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        }, message -> mentorError(state, retry, message));
    }

    private void mentorError(TextView state, TextView retry, String message) {
        state.setText(message);
        retry.setText(R.string.home_mentors_retry);
        retry.setVisibility(View.VISIBLE);
        retry.setOnClickListener(v -> loadMentors());
    }

    private void renderMentors(List<UserProfile> items) {
        mentors.setAdapter(new HomeSectionAdapter<>(items, R.layout.item_home_mentor,
                R.string.home_see_all_mentors, (row, mentor) -> {
                    ((TextView) row.findViewById(R.id.home_mentor_name)).setText(UsernameText.name(mentor.getFullName(), mentor.getUsername()));
                    ((TextView) row.findViewById(R.id.home_mentor_subtitle)).setText(mentor.getUniversity());
                    ((TextView) row.findViewById(R.id.home_mentor_bio)).setText(mentor.getBio() == null || mentor.getBio().trim().isEmpty()
                            ? getString(R.string.home_mentor_verified) : mentor.getBio());
                    ((TextView) row.findViewById(R.id.home_mentor_rating)).setText(getString(
                            R.string.home_mentor_rating, mentor.getAverageRating(), mentor.getTotalReviews()));
                    ImageView image = row.findViewById(R.id.home_mentor_avatar);
                    image.setContentDescription(mentor.getFullName());
                    RemoteImage.show(image, mentor.getAvatarUrl());
                    row.setOnClickListener(v -> startActivity(new Intent(this, MentorDetailActivity.class)
                            .putExtra("mentor_id", mentor.getId())));
                }, () -> startActivity(new Intent(this, MentorDirectoryActivity.class))));
    }

    @Override protected void onDestroy() {
        if (bannerRequest != null) bannerRequest.cancel();
        if (scholarshipRequest != null) scholarshipRequest.cancel();
        if (mentorRequest != null) mentorRequest.cancel();
        super.onDestroy();
    }

    private void setupBottomNavigation() {
        View navHome = findViewById(R.id.nav_home);
        View navRanking = findViewById(R.id.nav_mentor_ranking);
        View navCommunity = findViewById(R.id.nav_community);
        View navMessages = findViewById(R.id.nav_messages);
        View navProfile = findViewById(R.id.nav_profile);

        if (navHome != null)
            navHome.setOnClickListener(v -> getWindow().getDecorView().requestFocus());
        if (navRanking != null) {
            navRanking.setOnClickListener(
                    v -> {
                        Intent intent = new Intent(HomeActivity.this, MentorRankingActivity.class);
                        startActivity(intent);
                    });
        }
        if (navCommunity != null)
            navCommunity.setOnClickListener(
                    v -> {
                        Intent intent = new Intent(HomeActivity.this, CommunityActivity.class);
                        startActivity(intent);
                    });
        if (navMessages != null) {
            navMessages.setOnClickListener(
                    v -> {
                        Intent intent = new Intent(HomeActivity.this, MessagesActivity.class);
                        startActivity(intent);
                    });
        }
        if (navProfile != null)
            navProfile.setOnClickListener(
                    v -> {
                        Intent intent = new Intent(HomeActivity.this, ProfileActivity.class);
                        startActivity(intent);
                    });
    }
}
