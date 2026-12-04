# Khôi phục giao diện Kim Loan, giữ API hiện tại

> Tài liệu của phương án khôi phục trước đó. Bản hiện tại lấy nhánh thiết kế mới nhất; xem [DESIGN_SYSTEM_API_INTEGRATION.md](DESIGN_SYSTEM_API_INTEGRATION.md).

Mốc thiết kế: PR #12 của `loannguyen13`, commit hợp nhất
`99551a8d429836c16e61863afa1a04a3b0822fb5`, bao gồm thiết kế trong PR #11.
Nhánh sửa được tạo từ `develop` sau PR #18; không revert các commit nghiệp vụ.

## Cách khôi phục

| Phần | Layout sử dụng | Nghiệp vụ được giữ |
|---|---|---|
| Tin nhắn | `activity_messages`, `item_conversation` | Danh sách hội thoại API, tìm kiếm, phân trang, realtime, ID hội thoại thật |
| Chat | `activity_chat_detail`, `item_chat_incoming/outgoing` | Socket.IO, fallback polling, đọc tin, tải tin cũ, chống gửi trùng và giữ tin nháp |
| Thông báo | `activity_notifications`, `item_notification_card` | API thông báo, đã đọc, mở đúng đối tượng, realtime |
| Hồ sơ mentee | `activity_my_applications`, `item_my_application` | Trạng thái thật, CV riêng tư, chat, hoàn tất, hỗ trợ, báo cáo kết quả |
| Quản lý mentee | `activity_mentee_management`, `item_mentee_application` | Dùng cùng API hồ sơ mentoring; không khôi phục danh sách mẫu |
| Đăng ký mentee | `activity_mentee_registration` | Upload PDF và introduction tới API hiện tại; kiểm tra khả năng nhận hồ sơ của học bổng |
| Hồ sơ mentor/người dùng | `activity_personal_profile` | API hồ sơ, username, ảnh, nhắn tin; đăng ký đi đến form gốc |
| Đánh giá | `activity_mentor_review` | Chọn sao/nhận xét rồi gửi API có application_id; không gửi thành công giả |
| Bài của tôi/chi tiết bài | `activity_community`, `item_community_post` | Kiểm duyệt, lý do, nhắc tên và các API tương tác sẵn có |
| Tìm tài khoản | `activity_messages`, `item_conversation` | Tìm @username, mở đúng user ID hoặc trả kết quả nhắc tên |
| Minh chứng kết quả | `activity_submit_verification` | Upload PDF riêng tư, chọn kết quả/ghi chú trong hộp xác nhận, chờ admin xét |
| Hỗ trợ | `activity_notifications`, `item_notification_card` | Gửi và xem phản hồi từ API thật |
| Thông báo nền | Các hàng của `activity_account_settings` | Bật/tắt tự nguyện, quyền Android và foreground service không Firebase |
| Khám phá học bổng | Các điều khiển của PR #12 trong header adapter | Giữ sửa lỗi cuộn, API lọc/phân trang và tình trạng hạn nộp |

Không tạo một thiết kế HTML mới để thay thế thiết kế Android. Các Activity không còn
dùng `MobileScreen` để dựng lại toàn bộ màn hình bằng các thẻ và nút xếp dọc.

XML khám phá học bổng trong PR #12 có thẻ đóng không khớp và chứa điều khiển trực tiếp
trong RecyclerView. Vì vậy chỉ lấy đúng các thành phần hiển thị của PR đó vào header;
giữ cấu trúc ConcatAdapter đã sửa để màn vẫn inflate và cuộn được.

## Các điểm vào cho chức năng thêm sau PR #12

Để giữ bố cục gốc, các thao tác bổ sung được giữ trong menu ngữ cảnh:

- Nhấn giữ khu vực viết bài: Bài viết của tôi, Tìm người dùng.
- Nhấn giữ tên học bổng trên bảng xếp hạng: danh bạ mentor đã duyệt.
- Chạm thẻ hồ sơ mentoring rồi chọn Thao tác: CV, tiến trình, yêu cầu hỗ trợ và minh chứng.
- Nhấn giữ Đánh dấu tất cả đã đọc: thông báo nền và làm mới.
- Nhấn giữ hàng Giao diện trong cài đặt: thông báo trên thiết bị.
- Nhấn giữ Hạn nộp trong tìm học bổng: tình trạng còn hạn/đã hết hạn; nhấn thường vẫn chọn ngày.

Các menu này cần được người dùng xem lại khi duyệt PR; chúng không thêm nút lớn vào layout.

Giữ trường username khi đăng ký vì API hiện tại yêu cầu trường này. Không đưa trở lại
AI gợi ý sinh viên, điểm/kinh nghiệm giả hoặc thao tác giả theo dõi. Chỉ hiển thị các
tính năng API hỗ trợ; tệp đánh giá ảnh/video và đánh giá ẩn danh chưa được API hỗ trợ
nên không gửi giả qua form cũ.

## Kiểm tra

- XML và ID tài nguyên được kiểm tra trước khi tạo PR.
- Các test API qua UI được chuyển sang click hàng và form XML thật thay vì tìm nút sinh bằng code.
- GitHub Actions chạy `testDebugUnitTest assembleDebug lintDebug` và xuất APK cùng báo cáo.
- Chưa xác nhận độ khớp hình ảnh trên điện thoại thật; cần người dùng xem PR/APK trước khi merge.

Không thay backend, webadmin, schema hay dữ liệu EC2 trong PR này.
