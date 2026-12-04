# Home: banner admin chọn và hai danh sách vuốt

Banner lấy riêng GET /api/scholarships/featured; chỉ có các bài admin gán vị trí 1–5, đã duyệt và còn hạn. Không có thẻ Xem tất cả ở banner. Chạm banner mở chi tiết; không tự chọn bài thay admin khi danh sách rỗng. Ảnh thiếu/lỗi dùng minh họa gốc.

Hai danh sách bên dưới giữ kiểu thẻ của thiết kế hiện tại, cuộn ngang: tối đa 5 bản ghi và một thẻ Xem tất cả ở cuối. Thẻ cuối xuất hiện ngay sau số bản ghi thực có, kể cả chưa đủ 5; chỉ chạm mới chuyển màn. Vuốt không tự rời Home.

Học bổng sắp đến hạn gọi API danh sách, limit=5, deadline_asc. Mentor nổi bật gọi /api/mentors?featured=true&page=1&limit=5. API yêu cầu >=5 đánh giá hợp lệ từ hồ sơ hoàn thành, tài khoản hoạt động, có dịch vụ đã duyệt cho học bổng công khai/còn hạn. Sắp theo điểm TB, số đánh giá rồi ID. Home hiển thị điểm và số lượt để giải thích lựa chọn; không phải cá nhân hóa hay top 8 toàn hệ thống.

Xem tất cả học bổng mở màn tìm/lọc. Xem tất cả mentor mở danh sách mentor đã duyệt (có thể gồm người chưa đủ 5 đánh giá). Top 8 giữ riêng ở Ranking theo từng học bổng. Hồ sơ mentor từ Home hiển thị đánh giá tổng thể, ưu tiên dịch vụ còn hạn do backend trả; đăng ký dùng đúng ID dịch vụ đó.

Triển khai backend có migration 20261205_home_featured_scholarships.sql trước Android/webadmin. Admin chọn banner trong form sửa học bổng. Không cần tạo lại DB. Chưa áp dụng thay đổi lên EC2.
