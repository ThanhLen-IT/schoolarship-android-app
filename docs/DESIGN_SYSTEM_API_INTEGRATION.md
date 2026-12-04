# Giao diện feature/ui-design-system, kết nối API

Nguồn giao diện: `feature/ui-design-system`, commit `3898a1b85c03a15112d8bf377d82a05aeb9690e5`. Không dùng MobileScreen dựng màn bằng code. Các Activity dùng XML, drawable, màu và typography của nhánh thiết kế. Không đưa dữ liệu mẫu thành dữ liệu thật.

## Đường đi và API

| Chức năng | Đi tới trong app | API / hành vi |
| --- | --- | --- |
| Tài khoản | Đăng nhập / Đăng ký / Quên mật khẩu | Auth, OTP/reset; đăng nhập email hoặc username, đăng ký username; không giả lập OAuth |
| Hồ sơ | Profile → chạm tên/ảnh | GET me, PUT profile, upload avatar; username, trường/ngành/giới thiệu/kỹ năng |
| Cài đặt | Profile → Account settings | Đổi mật khẩu bằng mật khẩu hiện tại, logout, đóng tài khoản, cấu hình thông báo |
| Học bổng | Home / Discovery → thẻ học bổng | Bộ lọc, tìm kiếm, phân trang, hạn nộp, lưu/bỏ lưu, nội dung và official_url |
| Mentor | Ranking → chọn học bổng → mentor | Top 8; hồ sơ theo scholarship_id; chạm điểm/số đánh giá xem nhận xét thật; Thông tin dịch vụ mở mức phí/lịch hẹn/liên kết thanh toán API trả về |
| Danh bạ mentor | Nhấn giữ tên học bổng trên Ranking | Mentor đã duyệt, kể cả chưa có điểm; chọn mentor → hồ sơ → form Mentee gốc |
| Xác minh mentor | Profile → Đăng ký mentor → học bổng | Nộp PDF, trạng thái và lý do; nhấn giữ bộ lọc trạng thái để xem các hồ sơ đã gửi |
| Hồ sơ mentoring | Profile → Đơn ứng tuyển của tôi / Quản lý Mentee | GET mine phân trang 20; thẻ → GET chi tiết → Thao tác: CV, chat, chấp nhận/từ chối/bắt đầu/hoàn thành, yêu cầu hỗ trợ |
| Kết quả | Hồ sơ mentoring hoàn thành → Thao tác | Nộp PDF, lý do từ chối, gửi lại, xem tệp riêng tư; đánh giá mentor |
| Cộng đồng | Tab Community | Danh sách, tạo bài, bình luận/like, @mention; nhấn giữ khu vực viết bài để mở bài của tôi/tìm tài khoản |
| Tin nhắn | Tab Messages → hội thoại | Lịch sử, tải tin cũ, gửi chống trùng, đã đọc, Socket.IO và fallback; chỉ trò chuyện khi quan hệ mentoring hợp lệ |
| Thông báo | Chuông → thông báo | Đã đọc/đọc tất cả, mở đúng đối tượng; thông báo mentoring mở trực tiếp ID hồ sơ, không phụ thuộc trang danh sách |
| Hỗ trợ | Profile → Help center | Gửi ticket, xem lịch sử và phản hồi |
| Thông báo nền | Nhấn giữ hàng Giao diện trong cài đặt | Người dùng chủ động bật foreground service; không Firebase, không cam kết chạy sau force-stop |

## Giữ thiết kế, sửa cấu trúc cần thiết

- Giữ layout của nhánh thiết kế; thêm ID vào những ô điểm/đánh giá có sẵn để bind dữ liệu. Chưa có đánh giá thì hiện trạng thái trống; không dùng 4.9/5 hay 12 reviews mẫu.
- Thông tin dịch vụ dùng nút sẵn có trên hồ sơ và hộp thoại cùng theme. Backend chưa quy định đơn vị tiền tệ nên không tự gán VND/USD, không xử lý thanh toán trong app.
- Thêm trường username cùng kiểu input của form đăng ký vì API yêu cầu. Những thông tin kinh nghiệm, followers/connections và XP chưa có API đủ dữ liệu không hiển thị thành số liệu giả.
- Loại các hàng Quản lý Mentee bị lặp ID trong XML nguồn.
- Discovery giữ các điều khiển thiết kế trong header RecyclerView/ConcatAdapter để sửa XML/cuộn không hợp lệ, không đặt child trực tiếp trong RecyclerView.
- Các chức năng thêm sau thiết kế dùng lại layout/form/menu của nhóm. Google/Facebook chưa có API nên nút được vô hiệu hóa, không thông báo đăng nhập thành công giả. AI gợi ý cho sinh viên tiếp tục bị bỏ theo yêu cầu trước đó.

## Tương thích và xác minh

API chi tiết hồ sơ/phân trang cần backend PR #28 (hoặc code tương đương đã merge/triển khai). Các API còn lại dùng backend hiện có; không thay schema/reset DB trong PR Android này. Lỗi mạng/403/404 phải hiện đúng, không biến thành dữ liệu mẫu hay thành công giả.

GitHub Actions chạy `testDebugUnitTest assembleDebug lintDebug`, gồm kiểm tra Robolectric và MockWebServer qua XML gốc: auth, hồ sơ, mentor, CV/kết quả, phân trang, deep link, chat/notification, cộng đồng và tìm học bổng. Những kiểm tra này không gọi Gemini, gửi email hay ghi vào DB EC2. Cần kiểm tra thêm kết nối thật trên EC2/điện thoại sau khi backend và APK được cập nhật.

## Các cập nhật UI mới nhất được dùng

Bản này dùng cả form `dialog_edit_profile_fields`, nút Chỉnh sửa ở header hồ sơ, `bottom_sheet_comments`, `bottom_sheet_share`, các thẻ mentor trên chi tiết học bổng và bộ icon mới của nhánh thiết kế. Form sửa hồ sơ gọi PUT API; comment sheet phân trang/gửi bình luận thật, giữ nháp khi lỗi; share sheet sao chép hoặc mở chia sẻ hệ thống, không giả báo đã đăng Facebook. Tiêu đề bài viết lấy từ dòng đầu nội dung để phù hợp form soạn bài không có ô tiêu đề riêng.

Backend chưa có follow/connections, kinh nghiệm, ngày sinh/số điện thoại hoặc bình luận riêng cho học bổng. Các trường chưa có API không tự lưu cục bộ rồi báo đã lưu lên server; ngày sinh/số điện thoại được vô hiệu hóa và ghi rõ chưa hỗ trợ lưu. Bình luận trên chi tiết học bổng chuyển người dùng đến Cộng đồng; không hiển thị bình luận học bổng mẫu. Đây là giới hạn của API hiện có, không phải các màn hình mới bị bỏ quên.

## Viết bài và ảnh trực tiếp từ điện thoại

Ô nội dung hỗ trợ gõ ngay và mở bàn phím, không chuyển sang TextComposer. Public là nhãn cố định, bỏ chọn chế độ theo yêu cầu. Chọn ảnh JPEG/PNG/WebP từ bộ chọn máy; preview tại chỗ, nhấn giữ để đổi/bỏ; ảnh tối đa 5 MB được gửi multipart cùng nội dung. Lỗi gửi giữ nguyên nháp/ảnh, khóa nút trong lúc gửi để tránh bấm lặp. Chưa có ảnh vẫn dùng JSON cũ. Ảnh pending cần token, chỉ gửi token cho URL ảnh cùng origin backend và không cache. Nhánh này cần backend có POST multipart và GET ảnh theo trạng thái kiểm duyệt; không cần nhập URL ảnh.
