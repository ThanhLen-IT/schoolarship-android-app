# Bộ lọc danh mục

Mức tài trợ (type) và Chương trình (program_type) là hai lựa chọn độc lập. Bộ lọc hiển thị nhãn Việt từ metadata API, gửi value chuẩn; chọn Trao đổi không ngầm chọn mức tài trợ hay bậc học. Country dùng country_options để hiển thị tên Việt. Khôi phục state và nút xóa bộ lọc giữ/xóa cả hai lựa chọn.

Backend cần triển khai migration 20261204_scholarship_filter_taxonomy.sql trước Android này. Không tạo lại DB. Dữ liệu chương trình chưa được phân loại sẽ hiện Chưa xác định; app không đoán từ tiêu đề/bậc học.

Giữ các màu, font, nền và nút lọc của giao diện gốc; bổ sung ô Chương trình cùng kiểu nút trước hàng ngành/tài trợ/hạn nộp. Những phần UI khác giữ nguyên.

## Ngành học

Bộ lọc Ngành học lấy `major_options` từ API: hiển thị nhãn Việt, gửi `value` (ví dụ `computer_science`). Dùng lại nút và hộp chọn hiện có. Backend cũ chưa có `major_options` vẫn dùng mảng `majors`; chi tiết ưu tiên `major_labels`, dự phòng `majors`. Khi tải lại metadata hoặc khôi phục bộ lọc vẫn hiển thị nhãn; Xóa lọc bỏ cả major, mức tài trợ và chương trình.

Bài có nhiều ngành giữ đủ các ngành; ngành chưa nhận diện giữ nguyên. `all_fields` nghĩa là nguồn xác nhận Mọi ngành, khác lựa chọn Tất cả (bỏ lọc). Lọc một ngành bao gồm bài ghi Mọi ngành; bài thiếu ngành không tự trở thành Mọi ngành. Không gộp CNTT, Khoa học máy tính hoặc ngành tổng hợp với nhau. Cập nhật backend và chạy migration trước khi dùng bộ lọc mới.
