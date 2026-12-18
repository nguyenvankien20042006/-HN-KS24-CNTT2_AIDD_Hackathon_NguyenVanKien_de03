# Kế hoạch triển khai và nghiệm thu

Mỗi bước nghiệp vụ gồm API, lưu trữ và giao diện. Thử trên MySQL riêng nạp database/init.sql gốc, chạy backend bằng gradlew.bat bootRun và frontend bằng npm ci rồi npm run dev. Đối chiếu GET /api/health trước khi ghi dữ liệu.

1. Đọc sample-agent.diff, so sánh với đặc tả. Xác định ba lỗi bằng ca không tìm thấy, khung giờ đã huỷ và phí lẻ 500 đồng. Giữ nguyên tệp để đối chiếu với mục 5 của phiếu.
2. Sửa truy vấn, bộ lọc và check-in. Kiểm tra #18 đứng đầu, lọc đồng thời BOOKED và YOGA, loại lạ trả 400. Điểm danh #1, thử lại, thử #4 và mã không tồn tại.
3. Thêm bảng lịch sử bằng JPA và thao tác đổi lịch. Thử #8 lúc 07:00, 12:00, lần thứ ba, so sánh phí và số dòng sau tải lại. Thử mốc 16:30, 17:00, ngày +7 và +8. Với #5 so sánh 10:00 và 10:30 ngày 23/12. Kiểm tra giờ của #6 đã huỷ được dùng lại.
4. Thêm huỷ, xác nhận vắng và báo cáo. Thử MEMBER trước 0, 1, 2 và 3 ngày, GYM với #9, bên huỷ sai, buổi đã tập, #14 vắng. Đối chiếu doanh thu tháng 11/2026 với ba loại, thử tháng rỗng và sai định dạng.
5. Kiểm tra luồng React từ đặt, lọc đến đổi, xem lịch sử, huỷ, check-in và báo cáo. Tải lại trang, kiểm tra Console, chạy npm run build. Ghi kết quả thực tế vào submission.md kèm git log --oneline, git diff --stat từ commit gốc và git status. Rà soát lịch sử tệp trước khi đẩy main.
