package com.example.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class CreatePostActivity extends AppCompatActivity {

    private EditText etPostContent;
    private ImageView ivMediaPreview;
    private Uri selectedImageUri;
    private boolean publishing;
    private final ActivityResultLauncher<String[]> photoPickerLauncher = registerForActivityResult(
        new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri == null || publishing) return;
            try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch (SecurityException ignored) {}
            selectedImageUri = uri;
            showSelectedImage();
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_create_post);

        View rootView = findViewById(R.id.main);
        if (rootView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(
                    rootView,
                    (v, insets) -> {
                        Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

                        v.setPadding(
                                systemBars.left,
                                systemBars.top,
                                systemBars.right,
                                systemBars.bottom);

                        return insets;
                    });
        }

        // Back gesture callback
        getOnBackPressedDispatcher()
                .addCallback(
                        this,
                        new OnBackPressedCallback(true) {
                            @Override
                            public void handleOnBackPressed() {
                                handleBackNavigation();
                            }
                        });

        // Back button
        ImageButton btnBack = findViewById(R.id.btn_back_create_post);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> handleBackNavigation());
        }

        ApiUi.requireLogin(this);
        // Inputs & Preview
        etPostContent = findViewById(R.id.et_post_content);
        ivMediaPreview = findViewById(R.id.iv_selected_media_preview);
        if (savedInstanceState != null) {
            String uri = savedInstanceState.getString("draft_image_uri");
            if (uri != null) selectedImageUri = Uri.parse(uri);
        }
        showSelectedImage();
        findViewById(R.id.chip_location).setVisibility(View.GONE);
        findViewById(R.id.chip_mood).setVisibility(View.GONE);
        etPostContent.setFocusableInTouchMode(true);
        etPostContent.setOnClickListener(v -> showKeyboard());
        etPostContent.requestFocus();
        etPostContent.post(this::showKeyboard);
        ivMediaPreview.setOnLongClickListener(v -> {
            if (!publishing) new AlertDialog.Builder(this).setItems(new String[]{"Chọn ảnh khác", "Bỏ ảnh"}, (d, which) -> {
                if (which == 0) openPhotoPicker();
                else { selectedImageUri = null; showSelectedImage(); }
            }).show();
            return true;
        });

        // Image Selection Button
        ImageButton btnAddImage = findViewById(R.id.btn_add_post_image);
        if (btnAddImage != null) {
            btnAddImage.setOnClickListener(v -> openPhotoPicker());
        }

        // Public is the sole supported visibility, not a non-functional selector.
        View audience = findViewById(R.id.chip_audience);
        audience.setOnClickListener(null);
        audience.setClickable(false); audience.setFocusable(false);
        audience.setContentDescription("Bài viết công khai sau khi quản trị viên duyệt");

        // Publish Button
        Button btnPublish = findViewById(R.id.btn_publish_post);
        if (btnPublish != null) {
            btnPublish.setOnClickListener(v -> attemptPublish());
        }
    }

    private void showKeyboard() {
        if (publishing || isFinishing()) return;
        etPostContent.requestFocus();
        android.view.inputmethod.InputMethodManager manager = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (manager != null) manager.showSoftInput(etPostContent, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
    }

    private void showSelectedImage() {
        ivMediaPreview.setVisibility(selectedImageUri == null ? View.GONE : View.VISIBLE);
        com.bumptech.glide.Glide.with(this).load(selectedImageUri).into(ivMediaPreview);
        ivMediaPreview.setContentDescription("Ảnh đính kèm; nhấn giữ để đổi hoặc bỏ ảnh");
    }

    private void openPhotoPicker() {
        if (!publishing) photoPickerLauncher.launch(new String[]{"image/jpeg", "image/png", "image/webp"});
    }

    private void attemptPublish() {
        if (!ApiUi.requireLogin(this)) return;
        String content = etPostContent.getText().toString().trim(),
                title = content.split("\n", 2)[0];
        if (title.length() > 255) title = title.substring(0, 255);
        if (title.isEmpty() || title.length() > 255) {
            etPostContent.setError("Vui lòng nhập nội dung bài viết.");
            return;
        }
        if (content.isEmpty() || content.length() > 20000) {
            etPostContent.setError("Nội dung cần từ 1–20000 ký tự.");
            return;
        }
        if (publishing) return;
        publishing = true;
        findViewById(R.id.btn_publish_post).setEnabled(false);
        findViewById(R.id.btn_add_post_image).setEnabled(false);
        etPostContent.setEnabled(false);
        final String postTitle = title;
        if (selectedImageUri == null) {
            java.util.Map<String,Object> body = new java.util.HashMap<>();
            body.put("title", postTitle); body.put("content", content);
            send(ApiClient.getApiService().createPost(ApiUi.bearer(this), body));
        } else {
            Uri chosen = selectedImageUri;
            readImage(chosen, bytes -> {
                okhttp3.MultipartBody.Part image = okhttp3.MultipartBody.Part.createFormData("image", "post-image",
                    okhttp3.RequestBody.create(okhttp3.MediaType.parse(getContentResolver().getType(chosen) == null ? "image/jpeg" : getContentResolver().getType(chosen)), bytes));
                send(ApiClient.getApiService().createPostWithImage(ApiUi.bearer(this), MobileFiles.value(postTitle), MobileFiles.value(content), image));
            });
        }
    }

    private void readImage(Uri uri, java.util.function.Consumer<byte[]> done) {
        new Thread(() -> {
            try (java.io.InputStream in = getContentResolver().openInputStream(uri);
                    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
                if (in == null) throw new java.io.IOException("Không đọc được ảnh đã chọn.");
                byte[] buffer = new byte[8192]; int n;
                while ((n = in.read(buffer)) != -1) {
                    if (out.size() + n > 5 * 1024 * 1024) throw new java.io.IOException("Ảnh tối đa 5 MB; hãy chọn ảnh nhỏ hơn.");
                    out.write(buffer, 0, n);
                }
                byte[] bytes = out.toByteArray();
                runOnUiThread(() -> { if (ApiUi.alive(this)) done.accept(bytes); });
            } catch (Exception error) {
                runOnUiThread(() -> { if (ApiUi.alive(this)) failed(error.getMessage() == null ? "Không đọc được ảnh." : error.getMessage()); });
            }
        }, "read-post-image").start();
    }

    private void send(retrofit2.Call<ApiResponse<CommunityPost>> request) {
        ApiUi.request(this, request, result -> {
            ApiUi.error(this, "Đã gửi bài viết, đang chờ quản trị viên duyệt."); finish();
        }, this::failed);
    }

    private void failed(String message) {
        publishing = false;
        findViewById(R.id.btn_publish_post).setEnabled(true);
        findViewById(R.id.btn_add_post_image).setEnabled(true);
        etPostContent.setEnabled(true);
        ApiUi.error(this, message);
    }

    private void handleBackNavigation() {
        if (publishing) { ApiUi.error(this, "Đang gửi bài, vui lòng chờ kết quả."); return; }
        String content = etPostContent != null ? etPostContent.getText().toString().trim() : "";

        if (!TextUtils.isEmpty(content) || selectedImageUri != null) {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("Bỏ bài viết?");
            builder.setMessage("Nội dung bài viết chưa được lưu. Bạn có chắc muốn thoát?");
            builder.setPositiveButton("Bỏ", (dialog, which) -> finish());
            builder.setNegativeButton("Tiếp tục sửa", (dialog, which) -> dialog.dismiss());
            builder.show();
        } else {
            finish();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        if (selectedImageUri != null) state.putString("draft_image_uri", selectedImageUri.toString());
        super.onSaveInstanceState(state);
    }
}
