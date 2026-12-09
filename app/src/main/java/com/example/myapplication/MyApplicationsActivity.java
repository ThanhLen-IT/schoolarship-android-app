package com.example.myapplication;

import android.os.Bundle;
import android.widget.*;

import java.util.*;

public class MyApplicationsActivity extends androidx.appcompat.app.AppCompatActivity {
    private OriginalListScreen ui;
    private final List<ApplicationData> applications = new ArrayList<>();
    private String filter = "all";
    private boolean mentorMode;
    private boolean loading;
    private int page, pages = 1;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        mentorMode = this instanceof MenteeManagementActivity;
        ui =
                new OriginalListScreen(
                        this,
                        mentorMode
                                ? R.layout.activity_mentee_management
                                : R.layout.activity_my_applications,
                        mentorMode
                                ? R.id.recycler_mentee_applications
                                : R.id.recycler_my_applications,
                        mentorMode ? R.id.btn_back_mentee_mgmt : R.id.btn_back_my_applications);
        findViewById(R.id.btn_notifications)
                .setOnClickListener(
                        v ->
                                startActivity(
                                        new android.content.Intent(
                                                this, NotificationsActivity.class)));
        int[] chips =
                mentorMode
                        ? new int[] {
                            R.id.chip_filter_all,
                            R.id.chip_filter_pending,
                            R.id.chip_filter_approved,
                            R.id.chip_filter_rejected
                        }
                        : new int[] {
                            R.id.filter_all,
                            R.id.filter_pending,
                            R.id.filter_accepted,
                            R.id.filter_rejected
                        };
        String[] keys = {"all", "pending", "accepted", "rejected"};
        for (int i = 0; i < chips.length; i++) {
            String key = keys[i];
            findViewById(chips[i])
                    .setOnClickListener(
                            v -> {
                                filter = key;
                                renderAll();
                            });
        }
        EditText search = findViewById(mentorMode ? R.id.et_mentee_search : R.id.et_app_search);
        search.addTextChangedListener(
                new android.text.TextWatcher() {
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {}

                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        renderAll();
                    }

                    public void afterTextChanged(android.text.Editable s) {}
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ApiUi.requireLogin(this)) {
            load(1);
            String selected = getIntent().getStringExtra("application_id");
            if (selected != null) {
                getIntent().removeExtra("application_id");
                openApplication(selected);
            }
        }
    }

    private void load() { load(1); }

    private void load(int next) {
        if (loading) return;
        loading = true;
        ui.loading();
        ApiUi.request(
                this,
                ApiClient.getApiService().myApplications(ApiUi.bearer(this), next, 20, mentorMode ? "mentor" : "all"),
                r -> {
                    loading = false;
                    if (next == 1) applications.clear();
                    page = next;
                    pages = r.getTotalPages() == null ? page : Math.max(page, r.getTotalPages());
                    List<ApplicationData> rows =
                            r.getData() == null ? Collections.emptyList() : r.getData();
                    for (ApplicationData row : rows)
                        if (applications.stream().noneMatch(old -> java.util.Objects.equals(old.id, row.id))) applications.add(row);
                    renderAll();
                },
                m -> {
                    loading = false;
                    ui.failed(m, () -> load(next));
                });
    }

    private void renderAll() {
        EditText search = findViewById(mentorMode ? R.id.et_mentee_search : R.id.et_app_search);
        String term = search.getText().toString().toLowerCase(Locale.ROOT);
        List<OriginalListScreen.Row> rows = new ArrayList<>();
        int pending = 0, accepted = 0, rejected = 0, total = 0;
        for (ApplicationData a : applications) {
            boolean mentor = "mentor".equals(a.viewer_role);
            if (mentorMode && !mentor) continue;
            total++;
            if ("rejected".equals(a.status)) rejected++;
            if ("pending".equals(a.status)) pending++;
            if (Arrays.asList("accepted", "in_progress", "completed").contains(a.status))
                accepted++;
            if (!"all".equals(filter)
                    && !("accepted".equals(filter)
                            ? Arrays.asList("accepted", "in_progress", "completed")
                                    .contains(a.status)
                            : filter.equals(a.status))) continue;
            String name = mentor ? a.mentee_name : a.mentor_name;
            if (!((name == null ? "" : name) + " " + a.scholarship_title)
                    .toLowerCase(Locale.ROOT)
                    .contains(term)) continue;
            rows.add(
                    new OriginalListScreen.Row(
                            mentorMode
                                    ? R.layout.item_mentee_application
                                    : R.layout.item_my_application,
                            row -> {
                                if (mentorMode) {
                                    OriginalListScreen.text(
                                            row,
                                            R.id.tv_avatar_initials,
                                            name == null || name.isEmpty()
                                                    ? "?"
                                                    : name.substring(0, 1));
                                    OriginalListScreen.text(row, R.id.tv_mentee_name, name);
                                    OriginalListScreen.text(row, R.id.tv_mentee_university, "");
                                    OriginalListScreen.text(row, R.id.tv_status_badge, a.label());
                                    OriginalListScreen.text(
                                            row, R.id.tv_scholarship_pill, a.scholarship_title);
                                    OriginalListScreen.text(
                                            row, R.id.tv_mentee_description, a.introduction);
                                    row.findViewById(R.id.btn_view_full_profile)
                                            .setOnClickListener(v -> openApplication(a.id));
                                    row.findViewById(R.id.layout_card_actions)
                                            .setVisibility(
                                                    "pending".equals(a.status)
                                                            ? android.view.View.VISIBLE
                                                            : android.view.View.GONE);
                                    row.findViewById(R.id.btn_card_approve)
                                            .setOnClickListener(v -> progress(a, "accept"));
                                    row.findViewById(R.id.btn_card_reject)
                                            .setOnClickListener(v -> progress(a, "reject"));
                                } else {
                                    RemoteImage.show(row.findViewById(R.id.iv_mentor_avatar), mentor ? a.mentee_avatar_url : a.mentor_avatar_url);
                                    OriginalListScreen.text(row, R.id.tv_mentor_name, name);
                                    OriginalListScreen.text(
                                            row, R.id.tv_mentor_org, a.scholarship_title);
                                    OriginalListScreen.text(
                                            row,
                                            R.id.tv_application_date,
                                            OriginalUi.date(a.created_at, "dd/MM/yyyy"));
                                    OriginalListScreen.text(
                                            row, R.id.tv_app_status_label, a.label());
                                    OriginalListScreen.text(
                                            row, R.id.tv_application_objective, description(a));
                                    row.findViewById(R.id.btn_primary_action)
                                            .setVisibility(android.view.View.VISIBLE);
                                    row.findViewById(R.id.btn_primary_action)
                                            .setOnClickListener(
                                                    v ->
                                                            MobileForms.chat(
                                                                    this,
                                                                    mentor
                                                                            ? a.mentee_id
                                                                            : a.mentor_id));
                                    row.findViewById(R.id.btn_rate_mentor)
                                            .setVisibility(
                                                    !mentor && "completed".equals(a.status)
                                                            ? android.view.View.VISIBLE
                                                            : android.view.View.GONE);
                                    row.findViewById(R.id.btn_rate_mentor)
                                            .setOnClickListener(v -> rate(a));
                                }
                                row.setOnClickListener(v -> openApplication(a.id));
                            }));
        }
        if (mentorMode) {
            ((TextView) findViewById(R.id.tv_count_pending)).setText(String.valueOf(pending));
            ((TextView) findViewById(R.id.tv_count_approved)).setText(String.valueOf(accepted));
            ((TextView) findViewById(R.id.chip_filter_all)).setText("Tất cả (" + total + ")");
            ((TextView) findViewById(R.id.chip_filter_pending))
                    .setText("Chờ duyệt (" + pending + ")");
            ((TextView) findViewById(R.id.chip_filter_approved))
                    .setText("Đã nhận (" + accepted + ")");
            ((TextView) findViewById(R.id.chip_filter_rejected))
                    .setText("Từ chối (" + rejected + ")");
        }
        int[] chips =
                mentorMode
                        ? new int[] {
                            R.id.chip_filter_all,
                            R.id.chip_filter_pending,
                            R.id.chip_filter_approved,
                            R.id.chip_filter_rejected
                        }
                        : new int[] {
                            R.id.filter_all,
                            R.id.filter_pending,
                            R.id.filter_accepted,
                            R.id.filter_rejected
                        };
        String[] keys = {"all", "pending", "accepted", "rejected"};
        for (int i = 0; i < chips.length; i++) {
            boolean selected = filter.equals(keys[i]);
            TextView chip = findViewById(chips[i]);
            chip.setBackgroundResource(
                    selected
                            ? R.drawable.bg_welcome_button_primary
                            : R.drawable.bg_welcome_button_secondary);
            chip.setTextColor(
                    androidx.core.content.ContextCompat.getColor(
                            this, selected ? android.R.color.white : R.color.color_text_primary));
        }
        ui.rows(rows);
        ui.ready(rows.isEmpty());
        ui.more(page < pages, "Tải thêm hồ sơ", () -> load(page + 1));
    }

    private String description(ApplicationData a) {
        String text = a.introduction == null ? "" : a.introduction;
        if (!"completed".equals(a.status)) return text;
        if ("awarded".equals(a.scholarship_outcome) || "not_awarded".equals(a.scholarship_outcome))
            return text
                    + "\nAdmin đã xác nhận: "
                    + ("awarded".equals(a.scholarship_outcome)
                            ? "Đạt học bổng"
                            : "Không đạt học bổng");
        if ("pending".equals(a.outcome_submission_status))
            return text + "\nĐã gửi minh chứng, chờ admin duyệt.";
        if ("rejected".equals(a.outcome_submission_status))
            return text + "\nMinh chứng bị từ chối: " + a.outcome_review_note;
        return text + "\nChưa gửi minh chứng kết quả.";
    }

    private void openApplication(String id) {
        ApiUi.request(this, ApiClient.getApiService().application(ApiUi.bearer(this), id),
            r -> { if (r.getData() != null) actions(r.getData()); },
            message -> ApiUi.error(this, message));
    }

    private void actions(ApplicationData a) {
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        java.util.function.BiConsumer<String, Runnable> add =
                (label, run) -> {
                    labels.add(label);
                    actions.add(run);
                };
        boolean mentor = "mentor".equals(a.viewer_role);
        add.accept("Xem CV", () -> MobileFiles.openCv(this, a.id));
        add.accept("Trò chuyện", () -> MobileForms.chat(this, mentor ? a.mentee_id : a.mentor_id));
        if (mentor && "pending".equals(a.status)) {
            add.accept("Chấp nhận", () -> progress(a, "accept"));
            add.accept("Từ chối", () -> progress(a, "reject"));
        }
        if (mentor && "accepted".equals(a.status))
            add.accept("Bắt đầu mentoring", () -> progress(a, "start"));
        if (!mentor && "in_progress".equals(a.status)) {
            add.accept("Xác nhận hoàn thành", () -> progress(a, "complete"));
            add.accept(
                    "Gửi yêu cầu hỗ trợ",
                    () ->
                            MobileForms.input(
                                    this,
                                    "Yêu cầu hỗ trợ",
                                    "Nội dung cần Mentor phản hồi",
                                    false,
                                    value ->
                                            ApiUi.request(
                                                    this,
                                                    ApiClient.getApiService()
                                                            .responseRequest(
                                                                    ApiUi.bearer(this),
                                                                    a.id,
                                                                    MobileForms.body(
                                                                            "request_note", value)),
                                                    r -> requests(a),
                                                    m -> ApiUi.error(this, m))));
        }
        if ("in_progress".equals(a.status) || "completed".equals(a.status))
            add.accept("Các yêu cầu hỗ trợ", () -> requests(a));
        if (!mentor && "completed".equals(a.status)) {
            boolean verified =
                    "awarded".equals(a.scholarship_outcome)
                            || "not_awarded".equals(a.scholarship_outcome);
            if (!verified && !"pending".equals(a.outcome_submission_status))
                add.accept(
                        "rejected".equals(a.outcome_submission_status)
                                ? "Gửi lại minh chứng kết quả"
                                : "Báo cáo kết quả học bổng",
                        () ->
                                startActivity(
                                        new android.content.Intent(
                                                        this, SubmitOutcomeActivity.class)
                                                .putExtra("application_id", a.id)));
            if (a.outcome_submission_id != null)
                add.accept(
                        "Xem minh chứng kết quả đã gửi",
                        () -> MobileFiles.openOutcome(this, a.outcome_submission_id));
            add.accept("Đánh giá Mentor", () -> rate(a));
        }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(a.scholarship_title == null ? "Hồ sơ mentoring" : a.scholarship_title)
                .setMessage(description(a))
                .setPositiveButton(
                        "Thao tác",
                        (d, w) ->
                                new androidx.appcompat.app.AlertDialog.Builder(this)
                                        .setTitle("Thao tác hồ sơ")
                                        .setItems(
                                                labels.toArray(new String[0]),
                                                (dialog, n) -> actions.get(n).run())
                                        .show())
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void rate(ApplicationData a) {
        startActivity(
                new android.content.Intent(this, MentorReviewActivity.class)
                        .putExtra("application_id", a.id)
                        .putExtra("mentor_id", a.mentor_id)
                        .putExtra(MentorReviewActivity.EXTRA_MENTOR_NAME, a.mentor_name)
                        .putExtra(
                                MentorReviewActivity.EXTRA_SCHOLARSHIP_NAME, a.scholarship_title));
    }

    private void progress(ApplicationData a, String action) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setMessage("Xác nhận thay đổi trạng thái hồ sơ?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton(
                        "Xác nhận",
                        (d, w) ->
                                ApiUi.request(
                                        this,
                                        ApiClient.getApiService()
                                                .progress(
                                                        ApiUi.bearer(this),
                                                        a.id,
                                                        MobileForms.body("action", action)),
                                        r -> load(),
                                        m -> ApiUi.error(this, m)))
                .show();
    }

    private void requests(ApplicationData a) {
        ApiUi.request(
                this,
                ApiClient.getApiService().responseRequests(ApiUi.bearer(this), a.id),
                r -> {
                    List<MobileData.Request> list =
                            r.getData() == null ? Collections.emptyList() : r.getData();
                    if (list.isEmpty()) {
                        ApiUi.error(this, "Chưa có yêu cầu hỗ trợ.");
                        return;
                    }
                    String[] labels = new String[list.size()];
                    for (int i = 0; i < labels.length; i++)
                        labels[i] =
                                list.get(i).request_note
                                        + (list.get(i).responded_at == null
                                                ? " · Chưa phản hồi"
                                                : " · Đã phản hồi");
                    new androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Yêu cầu hỗ trợ")
                            .setItems(
                                    labels,
                                    (d, n) -> {
                                        MobileData.Request q = list.get(n);
                                        if ("mentor".equals(a.viewer_role)
                                                && q.responded_at == null)
                                            MobileForms.input(
                                                    this,
                                                    "Phản hồi",
                                                    q.request_note,
                                                    false,
                                                    value ->
                                                            ApiUi.request(
                                                                    this,
                                                                    ApiClient.getApiService()
                                                                            .respond(
                                                                                    ApiUi.bearer(
                                                                                            this),
                                                                                    q.id,
                                                                                    MobileForms
                                                                                            .body(
                                                                                                    "response_note",
                                                                                                    value)),
                                                                    x -> requests(a),
                                                                    m -> ApiUi.error(this, m)));
                                        else
                                            new androidx.appcompat.app.AlertDialog.Builder(this)
                                                    .setMessage(
                                                            q.request_note
                                                                    + "\n\n"
                                                                    + (q.response_note == null
                                                                            ? "Đang chờ Mentor phản"
                                                                                    + " hồi."
                                                                            : q.response_note))
                                                    .setPositiveButton("Đóng", null)
                                                    .show();
                                    })
                            .show();
                },
                m -> ApiUi.error(this, m));
    }
}
