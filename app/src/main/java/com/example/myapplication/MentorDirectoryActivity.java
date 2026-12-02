package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;

import retrofit2.Call;

import java.util.*;

/** Approved mentors are discoverable even before they have observations for Top 8. */
public class MentorDirectoryActivity extends androidx.appcompat.app.AppCompatActivity {
    private MobileScreen ui;
    private Button scholarshipButton;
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
        ui = new MobileScreen(this, "Tìm mentor");
        ui.text(
                ui.footer,
                "Chọn học bổng → mentor đã duyệt → gửi CV và giới thiệu. Mentor mới vẫn có thể nhận"
                    + " hồ sơ; Top 8 chỉ dành cho mentor đủ dữ liệu xếp hạng.",
                14);
        scholarshipButton =
                ui.button(
                        ui.footer,
                        title.isEmpty() ? "Chọn học bổng" : title,
                        () -> chooseScholarship());
        search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Tên hoặc @username mentor");
        if (state != null) search.setText(state.getString("search", ""));
        ui.footer.addView(search);
        ui.button(ui.footer, "Tìm kiếm", () -> load(1));
        ui.button(
                ui.footer,
                "Xem Top 8",
                () -> {
                    if (scholarship.isEmpty()) {
                        chooseScholarship();
                        return;
                    }
                    startActivity(
                            new Intent(this, MentorRankingActivity.class)
                                    .putExtra(
                                            MentorRankingActivity.EXTRA_SCHOLARSHIP_ID, scholarship)
                                    .putExtra(MentorRankingActivity.EXTRA_SCHOLARSHIP_NAME, title));
                });
        if (scholarship.isEmpty())
            ui.failed("Chọn học bổng để tìm mentor đã được duyệt.", () -> chooseScholarship());
        else load(1);
    }

    private void chooseScholarship() {
        if (scholarships.isEmpty()) {
            loadScholarships(1);
            return;
        }
        List<String> labels = new ArrayList<>();
        for (Scholarship s : scholarships) labels.add(s.getTitle());
        if (pickerPage < pickerPages) labels.add("Tải thêm học bổng…");
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Chọn học bổng")
                .setItems(
                        labels.toArray(new String[0]),
                        (dialog, index) -> {
                            if (index == scholarships.size()) {
                                loadScholarships(pickerPage + 1);
                                return;
                            }
                            Scholarship s = scholarships.get(index);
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
        if (scholarship.isEmpty()) {
            chooseScholarship();
            return;
        }
        if (n > 1 && loading) return;
        if (active != null) active.cancel();
        final int request = ++generation;
        loading = true;
        ui.loading();
        if (n == 1) activeSearch = search.getText().toString().trim().replaceFirst("^@", "");
        if (n == 1) {
            mentors.clear();
            ui.rows.removeAllViews();
        }
        active =
                ApiUi.request(
                        this,
                        ApiClient.getApiService().mentors(scholarship, activeSearch, n, 20),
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
        ui.rows.removeAllViews();
        for (UserProfile m : mentors) {
            LinearLayout row = ui.card();
            ui.text(row, UsernameText.name(m.getFullName(), m.getUsername()), 20);
            ui.text(row, m.getUniversity(), 14);
            ui.text(row, m.getBio(), 14);
            ui.text(row, "Đã duyệt cho học bổng này", 14);
            ui.button(
                    row,
                    "Xem hồ sơ và đăng ký",
                    () ->
                            startActivity(
                                    new Intent(this, MentorDetailActivity.class)
                                            .putExtra("mentor_id", m.getId())
                                            .putExtra("scholarship_id", scholarship)));
        }
        if (page < pages) ui.button(ui.rows, "Tải thêm mentor", () -> load(page + 1));
        ui.ready(mentors.isEmpty());
        if (mentors.isEmpty()) ui.state.setText("Chưa có mentor phù hợp cho học bổng này.");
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
