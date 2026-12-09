package com.example.myapplication;

import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

final class ProfileScholarshipTags {
    static void load(AppCompatActivity activity, String mentorId, boolean verified) {
        LinearLayout tags=activity.findViewById(R.id.layout_profile_scholarship_tags);
        if(tags==null)return;
        tags.removeAllViews();tags.setVisibility(View.GONE);
        tags.setTag(mentorId);
        if(!verified||mentorId==null)return;
        ApiUi.request(activity,ApiClient.getApiService().mentorHighlights(mentorId),r -> {
            if(!mentorId.equals(tags.getTag()))return;
            tags.removeAllViews();
            if(r.getData()==null)return;
            for(MobileData.MentorHighlight item:r.getData()) {
                if(item.rank==null||item.scholarship_id==null)continue;
                TextView label=new TextView(activity);
                label.setText("#"+item.rank+" · "+item.title+("provisional".equals(item.ranking_status)?" (tạm tính)":""));
                label.setTextSize(11);label.setTextColor(androidx.core.content.ContextCompat.getColor(activity,R.color.color_primary));
                label.setBackgroundResource(R.drawable.bg_welcome_button_secondary);
                int pad=(int)(6*activity.getResources().getDisplayMetrics().density);
                label.setPadding(pad,pad/2,pad,pad/2);label.setMaxLines(2);label.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,-2);params.topMargin=pad/2;tags.addView(label,params);
                label.setOnClickListener(v->activity.startActivity(new Intent(activity,MentorRankingActivity.class)
                        .putExtra(MentorRankingActivity.EXTRA_SCHOLARSHIP_ID,item.scholarship_id).putExtra(MentorRankingActivity.EXTRA_SCHOLARSHIP_NAME,item.title)));
            }
            tags.setVisibility(tags.getChildCount()>0?View.VISIBLE:View.GONE);
        },error -> {if(mentorId.equals(tags.getTag())){tags.removeAllViews();tags.setVisibility(View.GONE);}});
    }
}
