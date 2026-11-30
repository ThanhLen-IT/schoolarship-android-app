# Trang chính thức học bổng

Đồng bộ với backend và webadmin nhánh `feat/official-scholarship-url`.
Public scholarship JSON dùng `official_url` thay cho `application_link`.
`Scholarship.getOfficialUrl()` đọc trường mới; nút chi tiết **Trang chính thức học bổng** và thao tác chia sẻ dùng URL này.
Nếu chưa có URL, model trả chuỗi trống; không tự thay bằng source_url hoặc URL form đăng ký.
source_url trên backend tiếp tục giữ URL bài crawler; ứng dụng không đổi nó.

Sau khi backend chuyển DB trống, đăng xuất tài khoản cũ và đăng nhập/đăng ký lại vào DB mới.

Kiểm tra trong Android Studio: chạy `ApiContractTest`, build app, mở một học bổng có official_url và xác nhận nút mở trang thông tin chính thức.
Đã kiểm tra riêng model Java/Gson cho trường mới và trường hợp URL null. Chưa chạy được Gradle/Android build trong môi trường chỉnh sửa do không tải được Gradle distribution.
