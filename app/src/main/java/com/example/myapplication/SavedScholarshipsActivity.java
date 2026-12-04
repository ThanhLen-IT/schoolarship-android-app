package com.example.myapplication;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class SavedScholarshipsActivity extends AppCompatActivity {
    private final List<Scholarship> all = new ArrayList<>(), visible = new ArrayList<>();
    private ScholarshipResultAdapter adapter;
    private String query = "";
    private boolean loading, showPosts;
    private int postPage, postPages = 1, generation;
    private final List<CommunityPost> posts = new ArrayList<>();
    private final List<BookmarkedPostItem> visiblePosts = new ArrayList<>();
    private BookmarkedPostAdapter postAdapter;
    private RecyclerView list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_saved_scholarships);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, insets) -> {
                    androidx.core.graphics.Insets bars =
                            insets.getInsets(
                                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
                                            | androidx.core.view.WindowInsetsCompat.Type.ime());
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return insets;
                });
        findViewById(R.id.btn_back_saved_scholarships).setOnClickListener(v -> finish());
        findViewById(R.id.chip_bookmarked_posts).setOnClickListener(v -> switchTab(true));
        findViewById(R.id.chip_followed_scholarships).setOnClickListener(v -> switchTab(false));
        list = findViewById(R.id.recycler_saved_scholarships);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ScholarshipResultAdapter(visible, id -> remove(id));
        postAdapter = new BookmarkedPostAdapter(visiblePosts, (item, position) -> {
            ApiUi.request(this, ApiClient.getApiService().unbookmarkPost(ApiUi.bearer(this), item.getId()), response -> {
                posts.removeIf(p -> p.getId().equals(item.getId())); filter();
            }, message -> ApiUi.error(this, message));
        });
        list.setAdapter(adapter);
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(RecyclerView recycler, int dx, int dy) {
                if (showPosts && dy > 0 && !recycler.canScrollVertically(1) && postPage < postPages) loadPosts(postPage + 1);
            }
        });
        ((EditText) findViewById(R.id.et_saved_search))
                .addTextChangedListener(
                        new TextWatcher() {
                            public void beforeTextChanged(
                                    CharSequence s, int start, int count, int after) {}

                            public void afterTextChanged(Editable s) {}

                            public void onTextChanged(
                                    CharSequence s, int start, int before, int count) {
                                query = s.toString();
                                filter();
                            }
                        });
        findViewById(R.id.layout_empty_saved).setOnClickListener(v -> load());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ApiUi.requireLogin(this)) load();
    }

    private void switchTab(boolean postsTab) {
        generation++; loading = false; showPosts = postsTab;
        list.setAdapter(showPosts ? postAdapter : adapter);
        for (int id : new int[] {R.id.chip_bookmarked_posts, R.id.chip_followed_scholarships}) {
            boolean active = (id == R.id.chip_bookmarked_posts) == showPosts;
            TextView chip = findViewById(id);
            chip.setBackgroundResource(active ? R.drawable.bg_welcome_button_primary : R.drawable.bg_input_field);
            chip.setTextColor(active ? android.graphics.Color.WHITE : androidx.core.content.ContextCompat.getColor(this, R.color.color_text_primary));
        }
        load();
    }

    private void loadPosts(int page) {
        if (loading || !new TokenManager(this).isLoggedIn()) return;
        loading = true;
        final int revision = generation;
        ApiUi.request(this, ApiClient.getApiService().bookmarkedPosts(ApiUi.bearer(this), page, 20), response -> {
            if (revision != generation) return;
            loading = false; postPage = page;
            postPages = response.getTotalPages() == null ? page : response.getTotalPages();
            if (page == 1) posts.clear();
            if (response.getData() != null) posts.addAll(response.getData());
            filter();
        }, message -> {
            if (revision != generation) return;
            loading = false;
            ((TextView) findViewById(R.id.tv_empty_saved_text)).setText(message + " · Chạm để thử lại");
            findViewById(R.id.layout_empty_saved).setVisibility(View.VISIBLE);
        });
    }

    private void load() {
        if (showPosts) { loadPosts(1); return; }
        if (loading || !new TokenManager(this).isLoggedIn()) return;
        loading = true;
        final int revision = generation;
        ((TextView) findViewById(R.id.tv_empty_saved_text)).setText("Đang tải…");
        ApiUi.request(
                this,
                ApiClient.getApiService().getSavedScholarships(ApiUi.bearer(this)),
                result -> {
                    if (revision != generation) return;
                    loading = false;
                    all.clear();
                    if (result.getData() != null) all.addAll(result.getData());
                    filter();
                },
                message -> {
                    if (revision != generation) return;
                    loading = false;
                    all.clear();
                    filter();
                    ((TextView) findViewById(R.id.tv_empty_saved_text))
                            .setText(message + "\nChạm để thử lại.");
                });
    }

    private void filter() {
        if (showPosts) {
            visiblePosts.clear();
            String needle = query.toLowerCase(java.util.Locale.ROOT);
            for (CommunityPost p : posts) if ((p.getTitle() + " " + p.getAuthorName() + " " + p.getRawContent()).toLowerCase(java.util.Locale.ROOT).contains(needle))
                visiblePosts.add(new BookmarkedPostItem(p.getId(), p.getTitle(), p.getAuthorName(), ""));
            postAdapter.notifyDataSetChanged();
            findViewById(R.id.layout_empty_saved).setVisibility(visiblePosts.isEmpty() ? View.VISIBLE : View.GONE);
            ((TextView) findViewById(R.id.tv_empty_saved_text)).setText(posts.isEmpty() ? "Bạn chưa lưu bài viết nào. Chạm để tải lại." : "Không có kết quả phù hợp.");
            return;
        }
        visible.clear();
        String needle = query.toLowerCase(java.util.Locale.ROOT);
        for (Scholarship s : all)
            if ((s.getTitle() + " " + s.getOrganization())
                    .toLowerCase(java.util.Locale.ROOT)
                    .contains(needle)) visible.add(s);
        adapter.notifyDataSetChanged();
        findViewById(R.id.layout_empty_saved)
                .setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.tv_empty_saved_text))
                .setText(
                        all.isEmpty()
                                ? "Bạn chưa lưu học bổng nào. Chạm để tải lại."
                                : "Không có kết quả phù hợp.");
    }

    private void remove(String id) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setMessage("Bỏ lưu học bổng này?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton(
                        "Bỏ lưu",
                        (dialog, which) ->
                                ApiUi.request(
                                        this,
                                        ApiClient.getApiService()
                                                .unsaveScholarship(ApiUi.bearer(this), id),
                                        result -> {
                                            all.removeIf(s -> s.getId().equals(id));
                                            filter();
                                        },
                                        message -> ApiUi.error(this, message)))
                .show();
    }
}
