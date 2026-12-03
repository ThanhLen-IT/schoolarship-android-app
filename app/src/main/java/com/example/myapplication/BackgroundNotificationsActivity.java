package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

public class BackgroundNotificationsActivity extends androidx.appcompat.app.AppCompatActivity {
    private Button toggle;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        MobileScreen ui = new MobileScreen(this, "Thông báo trên thiết bị");
        ui.text(
                ui.rows,
                "Bật kết nối nền để nhận tin nhắn và thông báo khi bạn chuyển sang ứng dụng khác."
                    + " Khi bật, thiết bị sẽ hiện thông báo kết nối thường trực và có thể tốn thêm"
                    + " pin.",
                16);
        ui.text(
                ui.rows,
                "Không nhận được khi máy mất mạng, bị buộc dừng hoặc bị hệ thống chặn chạy nền. Mở"
                    + " lại app sẽ đồng bộ thông báo chưa đọc; mọi thông báo vẫn nằm trong hộp"
                    + " thư.",
                14);
        toggle =
                ui.button(
                        ui.footer,
                        "",
                        () -> {
                            if (BackgroundNotificationService.enabled(this)) {
                                BackgroundNotificationService.disable(this);
                                render();
                                return;
                            }
                            if (!ApiUi.requireLogin(this)) return;
                            if (android.os.Build.VERSION.SDK_INT >= 33
                                    && checkSelfPermission(
                                                    android.Manifest.permission.POST_NOTIFICATIONS)
                                            != android.content.pm.PackageManager
                                                    .PERMISSION_GRANTED) {
                                requestPermissions(
                                        new String[] {
                                            android.Manifest.permission.POST_NOTIFICATIONS
                                        },
                                        91);
                                return;
                            }
                            enable();
                        });
        ui.button(
                ui.footer,
                "Cài đặt thông báo của thiết bị",
                () ->
                        startActivity(
                                new Intent(
                                                android.provider.Settings
                                                        .ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(
                                                android.provider.Settings.EXTRA_APP_PACKAGE,
                                                getPackageName())));
        ui.ready(false);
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
