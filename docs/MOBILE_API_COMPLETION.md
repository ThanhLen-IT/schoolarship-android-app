# Ghép API vào giao diện gốc

Cần triển khai backend có migration `20261204_mobile_api_completion.sql` trước khi chạy Android này.

Các phần đã ghép, giữ layout gốc:

- Đăng ký: bật lại ngày sinh và số điện thoại, gửi trong cùng request đăng ký. Ngày sinh hiển thị dd/MM/yyyy, API lưu YYYY-MM-DD. Hai trường tùy chọn, không công khai trong hồ sơ người khác.
- Hồ sơ cá nhân: ô chức danh và tổ chức kinh nghiệm lưu vào experience_role/experience_organization, không dùng thay ô kỹ năng nữa. Kỹ năng cũ vẫn nằm trong DB, không bị xóa.
- Hồ sơ người khác: nút Theo dõi/Bỏ theo dõi gọi API, chỉ đổi trạng thái sau khi thành công và tải lại hồ sơ; hiển thị số người theo dõi, số đang theo dõi và số bài công khai.
- Cộng đồng: bật nút bookmark sẵn có; trạng thái is_saved/is_liked lấy từ API theo tài khoản. Lỗi ghi không đổi trạng thái tại máy.
- Đã lưu: bật tab Bài viết đã lưu, tải có phân trang và bỏ lưu qua API; bấm thẻ mở bài viết thật.
- Chi tiết học bổng: phần Bình luận mở bottom sheet có sẵn, đọc/viết đúng học bổng, không chuyển sang feed cộng đồng.

Theo lựa chọn của người dùng, chưa tạo thêm màn hình/menu/nút cho sửa/xóa bài hoặc bình luận, sửa dịch vụ mentor, hủy yêu cầu đang chờ, danh sách followers/following hoặc chỉnh ngày sinh/điện thoại sau đăng ký. Các API và phương thức Retrofit đã sẵn sàng; progress(action=cancel) dùng phương thức hiện có. Những UI này cần duyệt riêng sau.
