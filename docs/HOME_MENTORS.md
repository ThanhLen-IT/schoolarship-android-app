# Banner và mentor ở Home

Home giữ nguyên banner, hai thẻ học bổng và hai thẻ mentor trong thiết kế hiện tại.

- Banner 1/2 mở tìm học bổng; banner 3 mở danh sách mentor đã duyệt. Nút CTA và phần nền banner dùng cùng điều hướng. Vuốt vẫn chuyển giữa 3 banner.
- Hai thẻ mentor gọi GET /api/mentors?page=1&limit=2. Đây là khám phá mentor theo thứ tự API (đánh giá, XP, ID), không phải cá nhân hóa hoặc top 8 toàn hệ thống. Hiển thị tên/@username, trường, bio, avatar tròn từ API. Có trạng thái tải, rỗng và thử lại; không hiển thị hồ sơ mẫu khi API chưa có dữ liệu.
- Chạm thẻ mở hồ sơ mentor. API mentor/{id} đã hỗ trợ không truyền học bổng và trả scholarship_id của dịch vụ được chọn. Đăng ký mentoring dùng đúng ID/tên do API trả, không tự chọn học bổng trên máy khách. Không có dịch vụ thì nút đăng ký bị vô hiệu; dịch vụ hết hạn vẫn theo can_apply_for_mentoring.
- Xem tất cả mở MentorDirectoryActivity có sẵn; tải mentor toàn bộ ngay khi mở. Có thể lọc theo học bổng, tìm theo tên/@username, tải thêm và bỏ lọc trở lại danh sách chung. Xếp hạng top 8 vẫn ở màn Ranking theo học bổng, dùng API ranking hiện có.
- Khi quay lại Home, tải lại mentor để cập nhật các thay đổi duyệt/hồ sơ. Hủy request cũ khi tải lại hoặc đóng Home. Lỗi mentor không ngăn phần học bổng hoạt động.

Không cần migration hoặc cập nhật backend cho thay đổi này. Cần backend hiện tại có /api/mentors và /api/mentors/{id}; giữ nguyên DB đã chuẩn bị.

Kiểm thử HomeMentorsUiTest dùng HTTP fixture: tải hai/một/không mentor, lỗi rồi thử lại, điều hướng 3 banner và nền banner, mở hồ sơ từ Home rồi đăng ký theo dịch vụ thật trong response, danh sách chung → lọc → bỏ lọc. Các test không gọi EC2 hoặc gửi dữ liệu thật.
