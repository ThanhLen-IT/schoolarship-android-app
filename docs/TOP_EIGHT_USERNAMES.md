# Top 8 mentor, username và nhắc tên

Backend cần PR #23 và bản tích hợp/sửa lỗi #22 cùng migration 20261201_post_mentions.sql; không cần tạo lại database. Nhánh này đã chứa Android PR #13 (official_url), nên chỉ cần merge PR #14 vào develop.

- Ranking mỗi học bổng gọi API với `limit=8`. Backend giới hạn toàn bộ leaderboard còn 8 người có điểm trước khi phân trang; không bổ sung người chưa đủ dữ liệu.
- Hồ sơ → thông tin cá nhân → Chỉnh sửa username. Nhập `@len123` hoặc `len123`; hiển thị chữ thường, 3–30 chữ cái ASCII/số/gạch dưới. Lỗi trùng username hiển thị ngay trong hộp thoại và cho nhập lại.
- Đăng nhập nhận email hoặc username, có/không có `@`.
- Username hiển thị cùng họ tên trên hồ sơ, bảng mentor, chi tiết mentor và tác giả bài viết.
- Cộng đồng → Tìm người dùng bằng @username; có tải thêm, trạng thái lỗi và thử lại. Chọn kết quả để xem hồ sơ công khai hoặc nhắn tin.
- Soạn nội dung → Nhắc tên @username → tìm và chọn người. Cũng có thể tự nhập `@username` vào tiêu đề/nội dung.
- Nhắc tên hợp lệ trở thành liên kết trong feed/chi tiết bài viết, mở hồ sơ theo ID đã lưu; người được nhắc nhận thông báo mở đúng bài viết. Nhắc lặp chỉ có một thông báo; không tự thông báo cho chính mình.
- Username đổi hoặc được người khác lấy lại không đổi người nhận liên kết của bài cũ. Email/URL/username chưa tồn tại giữ nguyên văn bản.

Đã khôi phục XML discovery theo ConcatAdapter/header/footer hiện có (XML cũ đóng thẻ sai và lặp RecyclerView). Đã sửa phần merge chưa hoàn tất trong SignUpActivity và CommunityActivity, và thay LocalProfileStore không tồn tại bằng ProfileStore/RemoteImage đang dùng trong dự án.

## Sửa lỗi tích hợp

- Tích hợp official_url từ PR #13 và giữ đầy đủ UI username từ PR #14.
- Khôi phục danh sách hội thoại từ API, bỏ các đoạn dữ liệu mẫu không còn biến/hàm tương ứng trong MessagesActivity.
- Bổ sung ID nút tải thêm ranking đang được Activity tham chiếu.
- Xóa các hàng quản lý Mentee bị lặp ID trong layout hồ sơ, giữ một hàng với luồng phân quyền hiện tại.
- Dùng hằng LinearLayout.VERTICAL thay số nguyên để lint kiểm tra đúng.
- Thêm UsernameUiTest với MockWebServer/luồng callback Android: đăng nhập bằng handle, lỗi trùng rồi sửa thành công, liên kết nhắc tên theo ID, tìm người và mở đúng hội thoại.

## Kiểm tra

Đã chạy thành công trên JDK 25, Android SDK 37.0 và Build Tools 36.0.0:

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
```

26/26 test qua (gồm Robolectric UI), APK debug được tạo và lint không còn error/fatal. GitHub Actions tự chạy các lệnh này trên PR vào develop; APK debug và báo cáo được lưu trong artifact android-debug-and-reports 14 ngày. Các test dùng API mô phỏng, không gọi EC2 thật.

Trên Windows dùng gradlew.bat thay ./gradlew.
