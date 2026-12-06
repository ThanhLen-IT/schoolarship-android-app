package com.example.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Date;
import java.util.List;

public class ScholarshipResultAdapter
        extends RecyclerView.Adapter<ScholarshipResultAdapter.ViewHolder> {

    private final List<Scholarship> scholarshipList;
    private java.util.function.Consumer<String> remove;

    public ScholarshipResultAdapter(List<Scholarship> scholarshipList) {
        this.scholarshipList = scholarshipList;
    }

    public ScholarshipResultAdapter(
            List<Scholarship> items, java.util.function.Consumer<String> remove) {
        this(items);
        this.remove = remove;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view =
                LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_scholarship_result_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Scholarship scholarship = scholarshipList.get(position);
        holder.tvName.setText(scholarship.getTitle());

        String level = scholarship.getDegreeLevel();
        String major = scholarship.getFieldOfStudy();
        String categoryText = "";
        if (level != null && !level.isEmpty()) {
            categoryText = level;
        }
        if (major != null && !major.isEmpty()) {
            if (!categoryText.isEmpty()) categoryText += " · ";
            categoryText += major;
        }
        if (categoryText.isEmpty()) {
            categoryText = "Đối tượng: Học sinh, Sinh viên";
        }
        holder.tvCategory.setVisibility(View.VISIBLE);
        holder.tvCategory.setText(categoryText);

        // Dòng 1: Hạn chót
        String deadlineStr = scholarship.getDeadlineStr();
        if (deadlineStr == null || deadlineStr.isEmpty()) {
            deadlineStr = "Chưa công bố";
        }
        holder.tvDeadline.setText("Hạn chót: " + deadlineStr);

        // Dòng 2: Trạng thái & Tính số ngày còn lại
        Date deadlineDate = scholarship.getDeadlineDate();
        boolean isExpired = scholarship.isExpired();
        String statusText;

        if (deadlineDate == null) {
            statusText = "Chưa công bố hạn nộp";
            if (holder.tvStatus != null) {
                holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#64748B"));
            }
        } else {
            long diffMs = deadlineDate.getTime() - System.currentTimeMillis();
            long days = diffMs / (1000L * 60 * 60 * 24);

            if (isExpired || days < 0) {
                statusText = "Đã hết hạn";
                if (holder.tvStatus != null) {
                    holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#DC2626"));
                }
            } else if (days == 0) {
                statusText = "Hôm nay là hạn chót";
                if (holder.tvStatus != null) {
                    holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#15803D"));
                }
            } else {
                statusText = "Còn " + days + " ngày";
                if (holder.tvStatus != null) {
                    holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#15803D"));
                }
            }
        }

        if (holder.tvStatus != null) {
            holder.tvStatus.setText("Trạng thái: " + statusText);
        }

        RemoteImage.show(holder.ivLogo, scholarship.getImageUrl());
        holder.btnFollow.setText(remove == null ? "Lưu" : "Bỏ lưu");
        holder.btnFollow.setOnClickListener(
                v -> {
                    if (remove != null) {
                        remove.accept(scholarship.getId());
                        return;
                    }
                    android.content.Context context = v.getContext();
                    while (context instanceof android.content.ContextWrapper
                            && !(context instanceof android.app.Activity))
                        context = ((android.content.ContextWrapper) context).getBaseContext();
                    if (context instanceof android.app.Activity)
                        ApiUi.saveScholarship(
                                (android.app.Activity) context, scholarship.getId(), null);
                });
        holder.tvFindMentor.setOnClickListener(
                v -> {
                    android.content.Intent intent =
                            new android.content.Intent(v.getContext(), MentorRankingActivity.class);
                    intent.putExtra(
                            MentorRankingActivity.EXTRA_SCHOLARSHIP_ID, scholarship.getId());
                    v.getContext().startActivity(intent);
                });

        holder.itemView.setOnClickListener(
                v -> {
                    android.content.Intent intent =
                            new android.content.Intent(
                                    v.getContext(), ScholarshipDetailActivity.class);
                    intent.putExtra(
                            ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_ID, scholarship.getId());
                    intent.putExtra(
                            ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_TITLE,
                            scholarship.getTitle());
                    intent.putExtra(
                            ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_CATEGORY,
                            scholarship.getFieldOfStudy());
                    v.getContext().startActivity(intent);
                });
    }

    @Override
    public int getItemCount() {
        return scholarshipList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivLogo;
        TextView tvName, tvCategory, tvDeadline, tvStatus, btnFollow, tvFindMentor;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivLogo = itemView.findViewById(R.id.iv_scholarship_logo);
            tvName = itemView.findViewById(R.id.tv_scholarship_name);
            tvCategory = itemView.findViewById(R.id.tv_scholarship_category);
            tvDeadline = itemView.findViewById(R.id.tv_scholarship_deadline);
            tvStatus = itemView.findViewById(R.id.tv_scholarship_status);
            btnFollow = itemView.findViewById(R.id.btn_follow);
            tvFindMentor = itemView.findViewById(R.id.tv_find_mentor);
        }
    }
}
