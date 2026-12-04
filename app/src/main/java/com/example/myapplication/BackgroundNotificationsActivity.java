package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

public class BackgroundNotificationsActivity extends androidx.appcompat.app.AppCompatActivity {
    private TextView toggle;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        OriginalUi.mount(this, R.layout.activity_account_settings, R.id.btn_back_account_settings);
        OriginalUi.replaceText(
                findViewById(R.id.main),
                getString(R.string.account_settings_title),
                "Thông báo trên thiết bị");
        android.view.ViewGroup content =
                (android.view.ViewGroup)
                        ((android.view.View) findViewById(R.id.row_personal_info).getParent())
                                .getParent();
        OriginalUi.replaceText(
                content, getString(R.string.section_profile_info), "Thông báo khi chạy nền");
        OriginalUi.replaceText(
                content,
                getString(R.string.section_display),
                "Khi bật, Android hiện thông báo kết nối thường trực và có thể tốn pin hơn.");
        OriginalUi.replaceText(
                content,
                getString(R.string.section_account),
                "Không nhận khi mất mạng, bị buộc dừng hoặc hệ thống chặn chạy nền. Mở lại app để"
                    + " đồng bộ; thông báo trong app vẫn được giữ.");
        ((android.view.View) findViewById(R.id.row_dark_light_mode).getParent())
                .setVisibility(android.view.View.GONE);
        ((android.view.View) findViewById(R.id.row_logout).getParent())
                .setVisibility(android.view.View.GONE);
        android.view.ViewGroup toggleRow = findViewById(R.id.row_personal_info);
        toggle = (TextView) toggleRow.getChildAt(0);
        toggleRow.setOnClickListener(
                v -> {
                    if (BackgroundNotificationService.enabled(this)) {
                        BackgroundNotificationService.disable(this);
                        render();
                        return;
                    }
                    if (!ApiUi.requireLogin(this)) return;
                    if (android.os.Build.VERSION.SDK_INT >= 33
                            && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(
                                new String[] {android.Manifest.permission.POST_NOTIFICATIONS}, 91);
                        return;
                    }
                    enable();
                });
        android.view.ViewGroup settingsRow = findViewById(R.id.row_enable_mentor_mode);
        ((TextView) settingsRow.getChildAt(0)).setText("Cài đặt thông báo của thiết bị");
        settingsRow.setOnClickListener(
                v ->
                        startActivity(
                                new Intent(
                                                android.provider.Settings
                                                        .ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(
                                                android.provider.Settings.EXTRA_APP_PACKAGE,
                                                getPackageName())));
        render();
    }

    private void enable() {
        if (!androidx.core.app.NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            ApiUi.error(this, "Bật quyền thông báo trong cài đặt thiết bị trước.");
            return;
        }
        getSharedPreferences("background_notices", 0).edit().putBoolean("enabled", true).apply();
        try {
            androidx.core.content.ContextCompat.startForegroundService(
                    this, new Intent(this, BackgroundNotificationService.class));
        } catch (RuntimeException e) {
            BackgroundNotificationService.disable(this);
            ApiUi.error(this, "Chưa thể bật kết nối nền. Vui lòng thử lại khi ứng dụng đang mở.");
        }
        render();
    }

    private void render() {
        toggle.setText(
                BackgroundNotificationService.enabled(this)
                        ? "Tắt nhận thông báo nền"
                        : "Bật nhận thông báo nền");
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 91
                && results.length > 0
                && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) enable();
        else if (code == 91)
            ApiUi.error(this, "Chưa được cấp quyền. Bạn vẫn xem thông báo trong ứng dụng.");
    }
}
