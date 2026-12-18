# Đặc tả FitSlot cho lễ tân

Ngày nghiệp vụ TODAY lấy từ FITSLOT_TODAY (2026-12-22). Mọi API bên dưới dùng tiền nguyên VND, ngày YYYY-MM-DD và giờ HH:mm. Lỗi có dạng `{"error":"..."}`. Dữ liệu sai trả 400, không có buổi trả 404, vi phạm trạng thái hay quy tắc trả 409. Các thao tác ghi bên dưới chỉ áp dụng cho BOOKED.

## 4.1. Danh sách và điểm danh

- GET /api/bookings nhận status và category tùy chọn, kết hợp bằng AND. Lọc theo loại của HLV (YOGA, BOXING, FITNESS). Giá trị ngoài danh mục trả 400. Luôn xếp tăng theo sessionDate, startTime rồi id.
- POST /api/bookings/{id}/check-in chuyển thành CHECKED_IN khi ngày tập bằng TODAY. Từ chối cả ngày trước, ngày sau và điểm danh lặp bằng 409.
- Giữ API đặt buổi, danh sách HLV và kiểm tra sức khỏe. Giá khi đặt lấy từ HLV. Chỉ BOOKED và CHECKED_IN giữ giờ.

## 4.2. Đổi lịch

POST /api/bookings/{id}/reschedule nhận newDate và newStartTime. Từ chối 409 nếu ngày hiện tại của buổi không sau TODAY hoặc đã đổi đủ hai lần. Ngày mới phải có thật, sau TODAY và không quá ngày tập hiện tại cộng 7 ngày. Được đổi sớm hơn ngày cũ. Không được giữ nguyên cả ngày lẫn giờ.

Giờ bắt đầu từ 06:00, phút 00 hoặc 30, kết thúc muộn nhất 22:00 theo thời lượng HLV. Với buổi 90 phút, 20:30 hợp lệ và 21:00 sai. Loại chính buổi đang đổi khi kiểm tra trùng cùng HLV và ngày. Hai khoảng giao nhau nếu mỗi giờ bắt đầu nhỏ hơn giờ kết thúc của khoảng kia. Nối tiếp được phép, trùng trả 409.

Phí từng lần bằng 10% giá buổi nếu giờ mới trước 12:00, 20% từ 12:00 đến trước 17:00, 30% từ 17:00. Làm tròn từng khoản tới nghìn gần nhất, từ 500 đồng làm tròn lên. Giữ HLV và giá, tăng số lần, cộng phí và lưu lịch sử trong cùng giao dịch. Trả booking, fee và history. GET /api/bookings/{id}/history đọc theo thứ tự ghi. Mỗi dòng lưu buổi, ngày giờ cũ và mới, phí và ngày thực hiện. Hibernate tạo bảng khi khởi động với init.sql gốc. Không suy đoán lịch sử chi tiết nếu dữ liệu ban đầu chỉ có tổng phí.

## 4.3. Huỷ và báo cáo

POST /api/bookings/{id}/cancel yêu cầu cancelledBy là MEMBER hoặc GYM. Với MEMBER, tính khoảng cách ngày tập trừ TODAY. Từ 3 ngày phạt 0%, 1–2 ngày phạt 30%, đúng ngày phạt 50%, làm tròn như phí đổi. Hoàn giá trừ phạt, giữ phí đổi. GYM phạt 0 và hoàn cả giá lẫn phí đổi. Lưu CANCELLED, bên huỷ, ngày TODAY, tiền phạt và hoàn. Trả buổi cập nhật. Không cho điểm danh, đổi hoặc huỷ lại.

### Quyết định về học viên vắng mặt

Buổi đã qua ngày mà vẫn BOOKED có được hoàn tiền không? Lễ tân xác nhận bằng nút “Vắng mặt” (POST /api/bookings/{id}/no-show). Ghi CANCELLED, MEMBER và TODAY, giữ nguyên 100% giá làm phí phạt, không hoàn phí đổi hay giá buổi. HLV đã dành trọn khung giờ và phòng tập không thể bán lại. Thao tác riêng tránh ghi nhận nhầm khi lễ tân chưa đối soát. Huỷ thông thường cho buổi đã qua hoặc xác nhận vắng cho hôm nay/tương lai trả 409. Kiểm thử buổi #14 phải phạt 250.000, hoàn 0, chuyển CANCELLED, lần xác nhận sau trả 409.

### Báo cáo

GET /api/bookings/report?month=YYYY-MM yêu cầu đúng tháng lịch, thiếu hoặc sai trả 400. Nhóm theo loại HLV và ngày tập trong tháng, kể cả ngày cuối. Luôn trả đủ ba loại, mặc định 0. Đếm CHECKED_IN và CANCELLED riêng. Doanh thu chỉ cộng giá + phí đổi − tiền hoàn của hai trạng thái đó. Không cộng phí phạt lần hai.

## Ngoài phạm vi

Không thay dữ liệu mẫu, không quản trị HLV, đăng nhập, thanh toán thật, gửi thông báo hay tự động kết luận vắng mặt.
