package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

public class MentorDetailActivity extends androidx.appcompat.app.AppCompatActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String mentor = getIntent().getStringExtra("mentor_id"),
                scholarship = getIntent().getStringExtra("scholarship_id");
        if (mentor == null || mentor.isEmpty() || (scholarship != null && scholarship.isEmpty())) {
            finish();
            return;
        }
        OriginalUi.mount(this, R.layout.activity_personal_profile, R.id.btn_profile_back);
        findViewById(R.id.btn_profile_settings).setVisibility(View.GONE);
        findViewById(R.id.btn_follow_user).setVisibility(View.GONE);
        Button apply = findViewById(R.id.btn_register_mentee);
        apply.setEnabled(false);
        apply.setText("Đăng ký làm Mentee");
        Button chat = findViewById(R.id.btn_message_user);
        chat.setText("Nhắn tin");
        chat.setOnClickListener(v -> MobileForms.chat(this, mentor));
        findViewById(R.id.btn_follow_user).setVisibility(View.VISIBLE);
        ((Button) findViewById(R.id.btn_follow_user)).setText("Thông tin dịch vụ");
        findViewById(R.id.btn_follow_user).setEnabled(false);
        ApiUi.request(
                this,
                ApiClient.getApiService().mentor(mentor, scholarship),
                r -> {
                    if (r.getData() == null || r.getData().mentor == null) {
                        ApiUi.error(this, "Không có thông tin Mentor.");
                        return;
                    }
                    UserProfile user = r.getData().mentor;
                    OriginalUi.profile(this, user);
                    android.widget.TextView average = findViewById(R.id.tv_mentor_average_rating);
                    android.widget.TextView count = findViewById(R.id.tv_mentor_review_count);
                    average.setText(user.getAverageRating() == null ? "Chưa có đánh giá" : user.getAverageRating() + "/5");
                    count.setText("(" + user.getTotalReviews() + " đánh giá)");
                    View.OnClickListener reviews = v -> showReviews(r.getData());
                    average.setOnClickListener(reviews);
                    count.setOnClickListener(reviews);
                    findViewById(R.id.btn_follow_user).setEnabled(true);
                    findViewById(R.id.btn_follow_user).setOnClickListener(v -> showService(user));
                    // An unscoped profile from Home resolves the service context returned by the API.
                    String serviceScholarship = scholarship == null ? user.getScholarshipId() : scholarship;
                    boolean hasService = serviceScholarship != null && !serviceScholarship.isEmpty();
                    apply.setEnabled(hasService && user.canApplyForMentoring());
                    if (!hasService) apply.setText("Chưa có học bổng để đăng ký");
                    else if (!user.canApplyForMentoring()) apply.setText("Học bổng đã hết hạn");
                    apply.setOnClickListener(
                            v ->
                                    startActivity(
                                            new Intent(this, MenteeRegistrationActivity.class)
                                                    .putExtra("mentor_id", mentor)
                                                    .putExtra("scholarship_id", serviceScholarship)
                                                    .putExtra(
                                                            "scholarship_title",
                                                            user.getScholarshipName() == null
                                                                    ? getIntent().getStringExtra("scholarship_title")
                                                                    : user.getScholarshipName())));
                },
                m -> ApiUi.error(this, m));
    }
    private void showReviews(MobileData.Mentor data) {
        StringBuilder text = new StringBuilder();
        if (data.reviews != null) for (MobileData.Review review : data.reviews) {
            text.append(review.mentee_name == null ? "Mentee" : review.mentee_name)
                .append(" · ").append(review.rating).append("/5\n")
                .append(review.comment == null ? "" : review.comment).append("\n")
                .append(OriginalUi.date(review.created_at, "dd/MM/yyyy")).append("\n\n");
        }
        if (text.length() == 0) text.append("Chưa có đánh giá.");
        else if (data.mentor.getTotalReviews() > data.reviews.size())
            text.append("Đang hiển thị ").append(data.reviews.size()).append(" đánh giá mới nhất.");
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Đánh giá Mentor")
            .setMessage(text.toString()).setPositiveButton("Đóng", null).show();
    }

    private void showService(UserProfile user) {
        String text = "Học bổng: " + (user.getScholarshipName() == null ? "Chưa cập nhật" : user.getScholarshipName())
            + "\nMức phí/giờ: " + (user.getHourlyRate() == null ? "Chưa cập nhật" : user.getHourlyRate())
            + "\nĐơn vị tiền tệ và điều kiện thanh toán cần xác nhận trực tiếp với mentor.";
        java.util.List<String> labels = new java.util.ArrayList<>();
        java.util.List<Runnable> actions = new java.util.ArrayList<>();
        if (user.getBookingUrl() != null && !user.getBookingUrl().isEmpty()) {
            labels.add("Mở lịch hẹn"); actions.add(() -> ApiUi.openUrl(this, user.getBookingUrl()));
        }
        if (user.getPaymentUrl() != null && !user.getPaymentUrl().isEmpty()) {
            labels.add("Xem thông tin thanh toán"); actions.add(() -> ApiUi.openUrl(this, user.getPaymentUrl()));
        }
        androidx.appcompat.app.AlertDialog.Builder dialog = new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Thông tin dịch vụ").setMessage(text).setNegativeButton("Đóng", null);
        if (!labels.isEmpty()) dialog.setPositiveButton("Mở liên kết", (d,w) ->
            new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Liên kết của mentor")
                .setItems(labels.toArray(new String[0]), (box, index) -> actions.get(index).run()).show());
        dialog.show();
    }
}
