package com.example.myapplication;

import android.widget.TextView;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import retrofit2.Call;
import java.util.List;

/** Refresh authoritative unread count when visible or when a realtime notification arrives. */
final class NotificationBadge implements DefaultLifecycleObserver {
    private final AppCompatActivity activity;
    private final TextView badge;
    private final View bell;
    private Call<ApiResponse<List<MobileData.Notice>>> call;
    private final RealtimeClient.Listener listener = (event,data) -> {
        if ("new_notification".equals(event) || "connected".equals(event)) refresh();
    };
    NotificationBadge(AppCompatActivity activity, int bellId) {
        this.activity=activity; this.bell=activity.findViewById(bellId);
        badge=activity.findViewById(R.id.tv_notification_badge);
        ((View)bell.getParent()).setOnClickListener(v -> bell.performClick());
        activity.getLifecycle().addObserver(this);
    }
    @Override public void onStart(LifecycleOwner owner) { RealtimeClient.get().add(listener); }
    @Override public void onResume(LifecycleOwner owner) { refresh(); }
    @Override public void onStop(LifecycleOwner owner) { RealtimeClient.get().remove(listener); if(call!=null)call.cancel(); }
    private void refresh() {
        if(call!=null)call.cancel();
        if(!new TokenManager(activity).isLoggedIn()){render(0);return;}
        call=ApiUi.request(activity,ApiClient.getApiService().unreadNotifications(ApiUi.bearer(activity),1,1),r -> {
            render(r.getUnreadCount()==null ? (r.getTotal()==null?0:r.getTotal()) : r.getUnreadCount());
        },error -> {badge.setVisibility(View.GONE);bell.setContentDescription(activity.getString(R.string.notifications_desc));});
    }
    private void render(int count) {
        badge.setVisibility(count>0?View.VISIBLE:View.GONE);
        badge.setText(count>99?"99+":String.valueOf(count));
        bell.setContentDescription("Thông báo, " + count + " chưa đọc");
    }
}
