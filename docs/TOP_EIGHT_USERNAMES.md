# Top 8 mentor, username và nhắc tên

Backend cần code cùng tính năng và migration `20261201_post_mentions.sql`; không cần tạo lại database. Xem tài liệu cùng tên trong repo backend.

- Ranking mỗi học bổng gọi API với `limit=8`. Backend giới hạn toàn bộ leaderboard còn 8 người có điểm trước khi phân trang; không bổ sung người chưa đủ dữ liệu.
- Hồ sơ → thông tin cá nhân → Chỉnh sửa username. Nhập `@len123` hoặc `len123`; hiển thị chữ thường, 3–30 chữ cái ASCII/số/gạch dưới. Lỗi trùng username hiển thị ngay trong hộp thoại và cho nhập lại.
- Đăng nhập nhận email hoặc username, có/không có `@`.
- Username hiển thị cùng họ tên trên hồ sơ, bảng mentor, chi tiết mentor và tác giả bài viết.
- Cộng đồng → Tìm người dùng bằng @username; có tải thêm, trạng thái lỗi và thử lại. Chọn kết quả để xem hồ sơ công khai hoặc nhắn tin.
- Soạn nội dung → Nhắc tên @username → tìm và chọn người. Cũng có thể tự nhập `@username` vào tiêu đề/nội dung.
- Nhắc tên hợp lệ trở thành liên kết trong feed/chi tiết bài viết, mở hồ sơ theo ID đã lưu; người được nhắc nhận thông báo mở đúng bài viết. Nhắc lặp chỉ có một thông báo; không tự thông báo cho chính mình.
- Username đổi hoặc được người khác lấy lại không đổi người nhận liên kết của bài cũ. Email/URL/username chưa tồn tại giữ nguyên văn bản.

Đã khôi phục XML discovery theo ConcatAdapter/header/footer hiện có (XML cũ đóng thẻ sai và lặp RecyclerView). Đã sửa phần merge chưa hoàn tất trong SignUpActivity và CommunityActivity, và thay LocalProfileStore không tồn tại bằng ProfileStore/RemoteImage đang dùng trong dự án.

## Kiểm tra

Kiểm tra cú pháp Java/XML và logic chuẩn hóa username bằng JVM độc lập. `UsernameFeatureTest` bổ sung kiểm tra dữ liệu username/ranking/mentions (Gson). Chạy đầy đủ trên máy có Android SDK:

```bash
./gradlew testDebugUnitTest assembleDebug
```

Môi trường thực hiện chưa có SDK/Gradle cache và không tải được Gradle distribution, nên chưa xác nhận build APK hoặc chạy các test Gradle. Không gọi API EC2 thật trong các kiểm tra.
