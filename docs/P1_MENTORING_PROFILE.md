# Luồng đã thống nhất 1A – 2A – 3A – 4A

- **Tìm mentor**: chọn học bổng → danh sách mọi mentor đã duyệt (có tìm tên/@username và phân trang), gồm cả mentor chưa đủ dữ liệu xếp hạng → xem hồ sơ → gửi CV PDF và giới thiệu.
- Nút **Tất cả mentor đã duyệt / Đăng ký Mentee** từ Top 8 và **Tìm mentor và đăng ký Mentee** trong hồ sơ mở cùng luồng. Màn hình đăng ký cũ tự chuyển sang luồng thật; không báo thành công nếu chưa lưu API.
- **Top 8** vẫn là bảng xếp hạng riêng, tối đa tám mentor đủ dữ liệu thật cho học bổng đã chọn. Không cho điểm giả để lấp chỗ trống.
- **Hồ sơ mentoring**: mentor chấp nhận → bắt đầu → mentee xác nhận hoàn thành. Mentee có thể gửi yêu cầu hỗ trợ và đánh giá mentor theo luồng hiện có.
- Sau hoàn thành, mentee chọn **Báo cáo kết quả học bổng**, chọn đạt/không đạt, đính PDF minh chứng tối đa 5 MB, gửi admin duyệt. Chờ duyệt thì không gửi trùng. Bị từ chối sẽ hiện lý do và nút gửi lại. Chỉ kết quả admin xác nhận mới tính vào xếp hạng.
- **Chỉnh sửa hồ sơ** giữ giao diện hiện có: họ tên, @username, trường, ngành, giới thiệu, kỹ năng. Bấm avatar để chọn ảnh. Thông tin chưa có hiển thị trạng thái trống; không hiện học vấn, kinh nghiệm, thứ hạng hoặc XP mẫu.

## Phụ thuộc triển khai

Cập nhật backend và chạy `npm run migrate:mobile` (migration `20261202_mentoring_outcome_submissions.sql`) trước khi dùng APK mới. Webadmin có mục **Kết quả học bổng** để admin tải PDF và xét duyệt. Không tạo lại DB, không xóa dữ liệu cũ.

Android phát triển trên `develop`; PR này nhắm vào `develop`.

## Kiểm tra

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
```

`P1UiTest` kiểm tra chỉnh toàn bộ trường hồ sơ, trạng thái thiếu dữ liệu, nút chọn avatar, chuyển luồng đăng ký cũ, chọn mentor mới, gửi CV thật tới API giả lập, hiển thị lý do từ chối và gửi minh chứng thành công/thất bại. Kiểm tra quyền và tính điểm nằm trong test HTTP/SQL của backend. Cần kiểm tra thao tác chọn ảnh/PDF trên thiết bị thật trước khi demo.
