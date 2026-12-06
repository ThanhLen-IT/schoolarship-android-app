# Global Success — Android

Ứng dụng Android hỗ trợ tìm học bổng và kết nối mentor–mentee (đồ án NT118). Nhánh phát triển và tích hợp của nhóm là develop.

## Công nghệ và chức năng

Android Native, Gradle, XML, Retrofit, Glide, Socket.IO. Giao diện sử dụng tài nguyên thiết kế của nhóm; dữ liệu nghiệp vụ đến từ Backend.

- Đăng ký, đăng nhập email/username, hồ sơ, avatar, cài đặt và đổi/đặt lại mật khẩu.
- Home với banner do admin chọn và mentor nổi bật; tìm kiếm, bộ lọc, chi tiết, bình luận và lưu học bổng.
- Xếp hạng tối đa 8 mentor có điểm theo từng học bổng; xem hồ sơ, đánh giá, dịch vụ và đăng ký mentoring.
- Xác minh mentor bằng PDF, quản lý hồ sơ mentor/mentee, CV, tiến độ, kết quả và đánh giá.
- Cộng đồng: bài viết, ảnh, tương tác, lưu bài, theo dõi, username/@mention; bài mới qua kiểm duyệt.
- Chat, thông báo đọc/chưa đọc, nhắc hạn học bổng đã lưu và hỗ trợ.

Các chức năng phụ thuộc dữ liệu/API thực tế, không thay kết quả lỗi bằng dữ liệu mẫu. Không có Firebase, Google/Facebook login, xử lý thanh toán trong app hay AI gợi ý học bổng cho sinh viên. AI kiểm duyệt thuộc Backend và Web Admin.

## Yêu cầu

- Android Studio tương thích với dự án, JDK 25 (Gradle JDK).
- Android SDK API 37, Build Tools 36.0.0 theo workflow hiện tại; cài thành phần SDK được Gradle yêu cầu.
- Thiết bị Android API 24 trở lên hoặc emulator.
- Backend tương thích đã được khởi tạo và chạy đầy đủ migration.

## Lấy mã nguồn và chạy

~~~powershell
git clone -b develop https://github.com/ThanhLen-IT/schoolarship-android-app.git
cd schoolarship-android-app
~~~

Mở thư mục này trong Android Studio, chọn Gradle JDK phù hợp, đồng bộ Gradle và cài SDK cần thiết. Chọn thiết bị và chạy app. Mặc định API origin trong app/build.gradle.kts là https://scholarship-uit.duckdns.org/ .

Khi tái lập trên Backend độc lập, dùng Gradle property apiBaseUrl để build debug với origin mới. Phải giữ dấu / cuối và không thêm /api vào origin.

Windows PowerShell:

~~~powershell
.\gradlew.bat :app:assembleDebug "-PapiBaseUrl=https://YOUR_API_DOMAIN/"
~~~

Linux/macOS:

~~~bash
./gradlew :app:assembleDebug -PapiBaseUrl=https://YOUR_API_DOMAIN/
~~~

APK debug: app/build/outputs/apk/debug/app-debug.apk. Kết nối điện thoại đã bật USB debugging và cài APK vừa build, hoặc dùng Android Studio với cấu hình debug tương ứng. Nếu đổi môi trường, đăng xuất/xóa dữ liệu phiên test trước khi đăng nhập vào Backend mới. Release dùng origin mặc định trong cấu hình dự án; override trên chỉ áp dụng debug.

Khi cần kiểm thử Backend local bằng emulator, có thể dùng HTTP tới 10.0.2.2 và cổng API local tương ứng trong debug. Không nới lỏng xác thực TLS cho production.

## Kiểm thử

Windows:

~~~powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
~~~

Linux/macOS:

~~~bash
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
~~~

Test Gradle/MockWebServer/Robolectric không thay thế kiểm tra trên thiết bị thật. Kiểm tra đăng nhập, tìm kiếm, chi tiết học bổng, hồ sơ mentor, dữ liệu cộng đồng và mentoring với tài khoản kiểm thử của Backend tương ứng.

Socket.IO nhận sự kiện và đồng bộ inbox; thông báo khi app ở nền phụ thuộc người dùng bật foreground service, cấp quyền Android và điều kiện hệ điều hành/mạng. Không đảm bảo nhận ngay khi force-stop, Doze hoặc mất mạng. Không dùng Firebase.

## Repository liên quan

- [Backend](https://github.com/ThanhLen-IT/schoolarship-backend-app) — nhánh main, hướng dẫn DB/API.
- [Web Admin](https://github.com/ThanhLen-IT/scholarship-webadmin-coreui) — nhánh main.
