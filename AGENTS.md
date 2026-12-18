# Quy ước làm việc với FitSlot

- Đọc SPEC.md và PLAN.md trước mỗi bước. Giới hạn thay đổi trong nhóm chức năng đang kiểm tra. Giữ nguyên sample-agent.diff và database/init.sql.
- Chạy backend từ fitslot-booking/backend với JDK 17 và Gradle wrapper. Dùng MySQL 8 riêng cho kiểm thử vì init.sql xoá fitslot_db. Kiểm tra GET /api/health trả today đúng FITSLOT_TODAY trước khi thử API. Không lấy ngày từ đồng hồ máy.
- Dùng tên tiếng Anh cho tệp, lớp, hàm, biến, bảng và cột mới. Controller nhận tham số và trả JSON, service kiểm tra nghiệp vụ, repository truy vấn JPA. Đặt thay đổi trạng thái và lịch sử liên quan trong cùng giao dịch.
- Dùng LocalDate, LocalTime và số nguyên VND. Lấy giá từ buổi đã đặt khi tính phí. Không viết cứng mã buổi, mã HLV, tên, ngày mẫu, giá hoặc kết quả báo cáo.
- Trả lỗi JSON có trường error. Kiểm tra cả mã HTTP và dữ liệu sau thao tác bị từ chối. Mỗi thay đổi phải có ca đúng và ca sai trong phiếu nộp.
- React gọi /api qua frontend/src/api/bookingsApi.js. Sau khi ghi, tải lại dữ liệu theo bộ lọc đang chọn. Kiểm tra Console, tải lại trang và chạy npm run build trong frontend.
- Trước khi commit, xem git diff --cached --stat và danh sách tệp. Loại .env, .gradle, build, node_modules, dist, cấu hình IDE và dữ liệu thử. Chỉ đưa mẫu .env.example lên kho.
