package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import java.util.Arrays;
import java.util.List;

public class HomeActivity extends AppCompatActivity {
    private retrofit2.Call<ApiResponse<List<UserProfile>>> mentorRequest;
    private boolean resumeMentors;
    private String lastCalendarDay = Scholarship.todayInVietnam();

    @Override
    protected void onResume() {
        super.onResume();
        String day = Scholarship.todayInVietnam();
        if (resumeMentors) loadMentors();
        resumeMentors = true;
        if (!day.equals(lastCalendarDay)) {
            lastCalendarDay = day;
            loadScholarships();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);

        View rootView = findViewById(R.id.main);
        if (rootView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(
                    rootView,
                    (v, insets) -> {
                        Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

                        v.setPadding(
                                systemBars.left,
                                systemBars.top,
                                systemBars.right,
                                systemBars.bottom);

                        return insets;
                    });
        }

        // Notifications button
        View btnNotifications = findViewById(R.id.btn_notifications);
        if (btnNotifications != null) {
            btnNotifications.setOnClickListener(
                    v -> {
                        Intent intent = new Intent(HomeActivity.this, NotificationsActivity.class);
                        startActivity(intent);
                    });
        }

        findViewById(R.id.btn_home_search)
                .setOnClickListener(
                        v -> {
                            Intent intent = new Intent(this, ScholarshipDiscoveryActivity.class);
                            intent.putExtra(ScholarshipDiscoveryActivity.EXTRA_FOCUS_SEARCH, true);
                            startActivity(intent);
                        });

        // Setup Banner Carousel (3 banners: slide_1, nen1, nen2)
        setupBannerCarousel();

        findViewById(R.id.card_scholarship_1).setVisibility(View.GONE);
        findViewById(R.id.card_scholarship_2).setVisibility(View.GONE);
        // Home discovers approved mentors; scholarship-specific Top 8 stays in Ranking.
        findViewById(R.id.card_mentor_1).setVisibility(View.GONE);
        findViewById(R.id.card_mentor_2).setVisibility(View.GONE);
        loadScholarships();
        loadMentors();

        // View All Scholarships -> open ScholarshipDiscoveryActivity
        TextView tvViewAllScholarships = findViewById(R.id.tv_view_all_scholarships);
        if (tvViewAllScholarships != null) {
            tvViewAllScholarships.setOnClickListener(
                    v -> {
                        Intent intent =
                                new Intent(HomeActivity.this, ScholarshipDiscoveryActivity.class);
                        startActivity(intent);
                    });
        }

        // Bottom Navigation Tabs
        setupBottomNavigation();
    }

    private void loadScholarships() {
        findViewById(R.id.card_scholarship_1).setVisibility(View.GONE);
        findViewById(R.id.card_scholarship_2).setVisibility(View.GONE);
        ApiUi.request(
                this,
                ApiClient.getApiService()
                        .getScholarships(
                                null, null, null, 1, 2, "deadline_asc", null, null, null, null),
                result -> {
                    List<Scholarship> items = result.getData();
                    TextView heading = findViewById(R.id.tv_view_all_scholarships);
                    heading.setText(
                            items == null || items.isEmpty() ? "Tìm học bổng" : "Xem tất cả");
                    heading.setOnClickListener(
                            v ->
                                    startActivity(
                                            new Intent(this, ScholarshipDiscoveryActivity.class)));
                    if (items != null && !items.isEmpty())
                        bindScholarshipCard(
                                R.id.card_scholarship_1,
                                items.get(0),
                                R.drawable.nen1,
                                R.id.home_scholarship_title_a,
                                R.id.home_scholarship_type_a,
                                R.id.home_scholarship_deadline_a,
                                R.id.home_scholarship_meta_a,
                                R.id.home_scholarship_image_a);
                    if (items != null && items.size() > 1)
                        bindScholarshipCard(
                                R.id.card_scholarship_2,
                                items.get(1),
                                R.drawable.nen2,
                                R.id.home_scholarship_title_b,
                                R.id.home_scholarship_type_b,
                                R.id.home_scholarship_deadline_b,
                                R.id.home_scholarship_meta_b,
                                R.id.home_scholarship_image_b);
                },
                message -> {
                    TextView retry = findViewById(R.id.tv_view_all_scholarships);
                    retry.setText("Lỗi tải · Chạm thử lại");
                    retry.setOnClickListener(v -> loadScholarships());
                    ApiUi.error(this, message);
                });
    }

    private void bindScholarshipCard(
            int cardId,
            Scholarship scholarship,
            int imageResId,
            int titleId,
            int typeId,
            int deadlineId,
            int metaId,
            int imageId) {
        View card = findViewById(cardId);

        if (card == null) return;
        if (scholarship == null) {
            card.setVisibility(View.GONE);
            return;
        }
        card.setVisibility(View.VISIBLE);
        RemoteImage.show(findViewById(imageId), scholarship.getImageUrl());
        ((TextView) findViewById(titleId)).setText(scholarship.getTitle());
        ((TextView) findViewById(typeId)).setText(scholarship.getFundingType());
        ((TextView) findViewById(deadlineId))
                .setText(
                        getString(
                                R.string.scholarship_deadline_value,
                                scholarship.getDeadlineLabel()));
        ((TextView) findViewById(metaId))
                .setText(scholarship.getCountry() + " · " + scholarship.getDegreeLevel());
        findViewById(imageId).setContentDescription(scholarship.getTitle());
        card.setOnClickListener(
                v -> {
                    Intent intent = new Intent(this, ScholarshipDetailActivity.class);
                    intent.putExtra(
                            ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_ID, scholarship.getId());
                    intent.putExtra(
                            ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_TITLE,
                            scholarship.getTitle());
                    intent.putExtra(
                            ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_CATEGORY,
                            scholarship.getDegreeLevel());
                    intent.putExtra(ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_IMAGE, imageResId);
                    startActivity(intent);
                });
    }

    private void loadMentors() {
        if (mentorRequest != null) mentorRequest.cancel();
        findViewById(R.id.card_mentor_1).setVisibility(View.GONE);
        findViewById(R.id.card_mentor_2).setVisibility(View.GONE);
        TextView state = findViewById(R.id.tv_home_mentor_state);
        TextView all = findViewById(R.id.tv_view_all_mentors);
        state.setVisibility(View.VISIBLE);
        state.setText(R.string.home_mentors_loading);
        all.setText(R.string.view_all);
        all.setOnClickListener(v -> startActivity(new Intent(this, MentorDirectoryActivity.class)));
        mentorRequest = ApiUi.request(this, ApiClient.getApiService().mentors(null, null, 1, 2),
                response -> {
                    List<UserProfile> items = response.getData();
                    if (items == null || items.isEmpty()) {
                        state.setText(R.string.home_mentors_empty);
                        return;
                    }
                    state.setVisibility(View.GONE);
                    bindMentorCard(R.id.card_mentor_1, items.get(0), R.id.home_mentor_name_a,
                            R.id.home_mentor_subtitle_a, R.id.home_mentor_bio_a, R.id.home_mentor_avatar_a);
                    if (items.size() > 1) bindMentorCard(R.id.card_mentor_2, items.get(1),
                            R.id.home_mentor_name_b, R.id.home_mentor_subtitle_b,
                            R.id.home_mentor_bio_b, R.id.home_mentor_avatar_b);
                }, message -> {
                    state.setText(message);
                    all.setText(R.string.home_mentors_retry);
                    all.setOnClickListener(v -> loadMentors());
                });
    }

    private void bindMentorCard(int cardId, UserProfile mentor, int nameId,
                               int subtitleId, int bioId, int avatarId) {
        View card = findViewById(cardId);
        if (mentor == null || mentor.getId() == null) return;
        ((TextView) findViewById(nameId)).setText(UsernameText.name(mentor.getFullName(), mentor.getUsername()));
        String subtitle = mentor.getUniversity();
        if (subtitle == null || subtitle.trim().isEmpty()) subtitle = mentor.getMajor();
        ((TextView) findViewById(subtitleId)).setText(subtitle == null ? "" : subtitle);
        String bio = mentor.getBio();
        ((TextView) findViewById(bioId)).setText(bio == null || bio.trim().isEmpty()
                ? getString(R.string.home_mentor_verified) : bio);
        ImageView image = findViewById(avatarId);
        image.setContentDescription(mentor.getFullName());
        RemoteImage.show(image, mentor.getAvatarUrl());
        card.setVisibility(View.VISIBLE);
        card.setOnClickListener(v -> startActivity(new Intent(this, MentorDetailActivity.class)
                .putExtra("mentor_id", mentor.getId())));
    }

    @Override
    protected void onDestroy() {
        if (mentorRequest != null) mentorRequest.cancel();
        super.onDestroy();
    }

    private void setupBannerCarousel() {
        ViewPager2 viewPagerBanners = findViewById(R.id.view_pager_banners);
        LinearLayout layoutDots = findViewById(R.id.layout_pagination_dots);

        if (viewPagerBanners == null || layoutDots == null) return;

        List<HomeSliderItem> sliderItems =
                Arrays.asList(
                        new HomeSliderItem(
                                "Kết nối hôm nay,\nkiến tạo tương lai",
                                "Cùng bạn khám phá học bổng và\ntìm Mentor phù hợp nhất.",
                                "Khám phá cơ hội",
                                R.drawable.slide_1),
                        new HomeSliderItem(
                                "Khám phá học bổng",
                                "Tìm kiếm cơ hội học tập phù hợp với bạn.",
                                "Khám phá học bổng",
                                R.drawable.nen1),
                        new HomeSliderItem(
                                "Kết nối cùng Mentor",
                                "Cùng Mentor phát triển hành trình học tập và sự nghiệp.",
                                "Tìm Mentor",
                                R.drawable.nen2));

        HomeSliderAdapter adapter =
                new HomeSliderAdapter(
                        sliderItems,
                        (item, position) -> {
                            Intent intent =
                                    new Intent(
                                            HomeActivity.this, position == 2 ? MentorDirectoryActivity.class
                                                    : ScholarshipDiscoveryActivity.class);
                            startActivity(intent);
                        });
        viewPagerBanners.setAdapter(adapter);

        // Setup 3 pagination dots
        ImageView[] dots = new ImageView[sliderItems.size()];
        layoutDots.removeAllViews();

        for (int i = 0; i < sliderItems.size(); i++) {
            dots[i] = new ImageView(this);
            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins(6, 0, 6, 0);
            dots[i].setLayoutParams(params);

            dots[i].setImageResource(
                    i == 0
                            ? android.R.drawable.presence_online
                            : android.R.drawable.presence_invisible);
            layoutDots.addView(dots[i]);
        }

        viewPagerBanners.registerOnPageChangeCallback(
                new ViewPager2.OnPageChangeCallback() {
                    @Override
                    public void onPageSelected(int position) {
                        super.onPageSelected(position);
                        for (int i = 0; i < dots.length; i++) {
                            dots[i].setImageResource(
                                    i == position
                                            ? android.R.drawable.presence_online
                                            : android.R.drawable.presence_invisible);
                        }
                    }
                });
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

    // Banner Adapter for ViewPager2
    private static class BannerAdapter
            extends RecyclerView.Adapter<BannerAdapter.BannerViewHolder> {
        private final List<Integer> images;

        public BannerAdapter(List<Integer> images) {
            this.images = images;
        }

        @NonNull
        @Override
        public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view =
                    LayoutInflater.from(parent.getContext())
                            .inflate(R.layout.item_banner, parent, false);
            view.setLayoutParams(
                    new ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT));
            return new BannerViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
            holder.imageView.setImageResource(images.get(position));
            holder.ctaButton.setOnClickListener(
                    v ->
                            Toast.makeText(v.getContext(), "Banner CTA clicked", Toast.LENGTH_SHORT)
                                    .show());
        }

        @Override
        public int getItemCount() {
            return images.size();
        }

        static class BannerViewHolder extends RecyclerView.ViewHolder {
            ImageView imageView;
            TextView ctaButton;

            public BannerViewHolder(@NonNull View itemView) {
                super(itemView);
                imageView = itemView.findViewById(R.id.iv_banner_image);
                ctaButton = itemView.findViewById(R.id.btn_banner_cta);
            }
        }
    }
}
