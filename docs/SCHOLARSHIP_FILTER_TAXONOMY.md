# Bộ lọc danh mục

Mức tài trợ (type) và Chương trình (program_type) là hai lựa chọn độc lập. Bộ lọc hiển thị nhãn Việt từ metadata API, gửi value chuẩn; chọn Trao đổi không ngầm chọn mức tài trợ hay bậc học. Country dùng country_options để hiển thị tên Việt. Khôi phục state và nút xóa bộ lọc giữ/xóa cả hai lựa chọn.

Backend cần triển khai migration 20261204_scholarship_filter_taxonomy.sql trước Android này. Không tạo lại DB. Dữ liệu chương trình chưa được phân loại sẽ hiện Chưa xác định; app không đoán từ tiêu đề/bậc học.

Giữ các màu, font, nền và nút lọc của giao diện gốc; bổ sung ô Chương trình cùng kiểu nút trước hàng ngành/tài trợ/hạn nộp. Những phần UI khác giữ nguyên.
