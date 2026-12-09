package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;

import retrofit2.Call;

import java.util.*;

/** Approved mentors are discoverable even before they have observations for Top 8. */
public class MentorDirectoryActivity extends androidx.appcompat.app.AppCompatActivity {
    private OriginalListScreen ui;
    private TextView scholarshipButton;
    private EditText search;
    private String scholarship = "", title = "";
    private int page, pages, generation;
    private String activeSearch = "";
    private boolean loading, picking;
    private int pickerPage, pickerPages;
    private final List<Scholarship> scholarships = new ArrayList<>();
    private final List<UserProfile> mentors = new ArrayList<>();
    private Call<ApiResponse<List<UserProfile>>> active;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        scholarship =
                state == null
                        ? getIntent().getStringExtra("scholarship_id")
                        : state.getString("scholarship_id", "");
        title =
                state == null
                        ? getIntent().getStringExtra("scholarship_title")
                        : state.getString("scholarship_title", "");
        if (scholarship == null) scholarship = "";
        if (title == null) title = "";
        ui =
                new OriginalListScreen(
                        this,
                        R.layout.activity_mentor_ranking,
                        R.id.recycler_mentor_ranking,
                        R.id.btn_back_mentor_ranking);
        OriginalUi.replaceText(
                findViewById(R.id.main),
                getString(R.string.mentor_ranking_title),
                "Tìm Mentor đã duyệt");
        scholarshipButton = findViewById(R.id.tv_scholarship_ranking_title);
        scholarshipButton.setText(title.isEmpty() ? "Tất cả học bổng" : title);
        scholarshipButton.setOnClickListener(v -> chooseScholarship());
        findViewById(R.id.et_filter_scholarship).setOnClickListener(v -> chooseScholarship());
        findViewById(R.id.btn_reset_scholarship).setOnClickListener(v -> {
            scholarship = "";
            title = "";
            scholarshipButton.setText("Tất cả học bổng");
            load(1);
        });
        search = findViewById(R.id.et_filter_mentor);
        search.setHint("Tên hoặc @username mentor");
        if (state != null) search.setText(state.getString("search", ""));
        search.setOnEditorActionListener(
                (v, action, event) -> {
                    load(1);
                    return true;
                });
        findViewById(R.id.btn_reset_mentor)
                .setOnClickListener(
                        v -> {
                            search.setText("");
                            load(1);
                        });
        registerForContextMenu(scholarshipButton);
        load(1);
    }

    private void chooseScholarship() {
        if (scholarships.isEmpty()) {
            loadScholarships(1);
            return;
        }
        List<String> labels = new ArrayList<>();
        labels.add("Tất cả học bổng");
        for (Scholarship s : scholarships) labels.add(s.getTitle());
        if (pickerPage < pickerPages) labels.add("Tải thêm học bổng…");
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Chọn học bổng")
                .setItems(
                        labels.toArray(new String[0]),
                        (dialog, index) -> {
                            if (index == 0) {
                                scholarship = "";
                                title = "";
                                scholarshipButton.setText("Tất cả học bổng");
                                load(1);
                                return;
                            }
                            if (index - 1 == scholarships.size()) {
                                loadScholarships(pickerPage + 1);
                                return;
                            }
                            Scholarship s = scholarships.get(index - 1);
                            scholarship = s.getId();
                            title = s.getTitle();
                            scholarshipButton.setText(title);
                            search.setText("");
                            load(1);
                        })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void loadScholarships(int n) {
        if (picking) return;
        picking = true;
        ApiUi.request(
                this,
                ApiClient.getApiService()
                        .getScholarships(
                                null, null, null, n, 100, "title_asc", null, null, null, null),
                r -> {
                    picking = false;
                    if (n == 1) scholarships.clear();
                    if (r.getData() != null) scholarships.addAll(r.getData());
                    pickerPage = n;
                    pickerPages = r.getTotalPages() == null ? n : r.getTotalPages();
                    if (scholarships.isEmpty()) ApiUi.error(this, "Chưa có học bổng công khai.");
                    else chooseScholarship();
                },
                message -> {
                    picking = false;
                    ApiUi.error(this, message);
                });
    }

    private void load(int n) {
        if (n > 1 && loading) return;
        if (active != null) active.cancel();
        final int request = ++generation;
        loading = true;
        ui.loading();
        if (n == 1) activeSearch = search.getText().toString().trim().replaceFirst("^@", "");
        if (n == 1) {
            mentors.clear();
            ui.rows(new ArrayList<>());
        }
        active =
                ApiUi.request(
                        this,
                        ApiClient.getApiService().mentors(scholarship.isEmpty() ? null : scholarship, activeSearch, n, 20),
                        r -> {
                            if (request != generation) return;
                            loading = false;
                            page = n;
                            pages = r.getTotalPages() == null ? n : r.getTotalPages();
                            if (r.getData() != null) mentors.addAll(r.getData());
                            render();
                        },
                        message -> {
                            if (request == generation) {
                                loading = false;
                                ui.failed(message, () -> load(n));
                            }
                        });
    }

    private void render() {
        List<OriginalListScreen.Row> rows = new ArrayList<>();
        for (UserProfile m : mentors)
            rows.add(
                    new OriginalListScreen.Row(
                            R.layout.item_mentor_ranking_row,
                            row -> {
                                OriginalListScreen.text(row, R.id.tv_rank, "");
                                OriginalListScreen.text(
                                        row,
                                        R.id.tv_mentor_name,
                                        UsernameText.name(m.getFullName(), m.getUsername()));
                                for (int id :
                                        new int[] {
                                            R.id.tv_total,
                                            R.id.tv_success_rate,
                                            R.id.tv_avg_rating,
                                            R.id.tv_completion_rate,
                                            R.id.tv_response_rate
                                        }) OriginalListScreen.text(row, id, "—");
                                OriginalListScreen.text(row, R.id.tv_avg_rating,
                                        m.getAverageRating() == null ? "—" : m.getAverageRating() + "/5");
                                row.setOnClickListener(v -> {
                                    Intent intent = new Intent(this, MentorDetailActivity.class)
                                            .putExtra("mentor_id", m.getId());
                                    if (!scholarship.isEmpty()) intent.putExtra("scholarship_id", scholarship)
                                            .putExtra("scholarship_title", title);
                                    startActivity(intent);
                                });
                            }));
        ui.rows(rows);
        ui.more(page < pages, "Tải thêm mentor", () -> load(page + 1));
        ui.ready(mentors.isEmpty());
    }

    @Override
    public void onCreateContextMenu(
            android.view.ContextMenu menu,
            android.view.View v,
            android.view.ContextMenu.ContextMenuInfo info) {
        menu.add("Xem Top 8")
                .setOnMenuItemClickListener(
                        item -> {
                            if (scholarship.isEmpty()) chooseScholarship();
                            else
                                startActivity(
                                        new Intent(this, MentorRankingActivity.class)
                                                .putExtra(
                                                        MentorRankingActivity.EXTRA_SCHOLARSHIP_ID,
                                                        scholarship)
                                                .putExtra(
                                                        MentorRankingActivity
                                                                .EXTRA_SCHOLARSHIP_NAME,
                                                        title));
                            return true;
                        });
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putString("scholarship_id", scholarship);
        state.putString("scholarship_title", title);
        state.putString("search", search.getText().toString());
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onDestroy() {
        if (active != null) active.cancel();
        super.onDestroy();
    }
}
