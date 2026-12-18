# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 03
- **Họ và tên:** Nguyễn Văn Kiên
- **Lớp:** HN-KS24-CNTT2
- **Link repository GitHub:** https://github.com/nguyenvankien20042006/-HN-KS24-CNTT2_AIDD_Hackathon_NguyenVanKien_de03
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** Java 17.0.12, Node.js 24.13.0

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent

Ba tệp ở thư mục gốc được ghi nhận trong commit `52ce48b`, trước các commit chức năng.

- [AGENTS.md](AGENTS.md) quy định cách viết, kiểm thử và giới hạn tệp được commit.
- [SPEC.md](SPEC.md) mô tả API, trường hợp biên và phạm vi. Mục 4.3, phần **Quyết định về học viên vắng mặt**, ghi cách xử lý, lý do và ca kiểm.
- [PLAN.md](PLAN.md) chia việc theo bước, kèm cách nghiệm thu.

## 2. Thứ tự, bộ lọc và check-in (4.1)

Chạy trên MySQL 8.0.46 riêng, nạp `fitslot-booking/database/init.sql` gốc, khởi động bằng `gradlew.bat bootRun`. GET /api/health trả `today = 2026-12-22`. Các mục 2–4 ghi kết quả rút gọn của cùng lượt thử API bằng Node.js fetch, theo thứ tự, không nạp lại dữ liệu giữa các mục. Các đường dẫn ngắn bên dưới có tiền tố `http://localhost:8080/api/bookings`. POST gửi JSON với Content-Type application/json.

| Yêu cầu | HTTP | Kết quả quan sát |
|---|---:|---|
| GET /api/bookings | 200 | ID lần lượt 18, 17, 16, 22, 20, 13, 15, 14, 11, 1, 3, 12, 4, 10, 2, 8, 5, 6, 9, 7, 19, 21. Trước sửa, #12 đứng đầu. |
| GET ?status=BOOKED&category=YOGA | 200 | 1, 8, 9, 21 |
| GET ?category=SWIM | 400 | Invalid category filter |
| GET ?status=BAD | 400 | Invalid status filter |
| POST /1/check-in hai lần | 200 rồi 409 | CHECKED_IN, sau đó Only BOOKED sessions can be changed |
| POST /4/check-in | 409 | Check-in is only allowed on the session date |
| POST /99999/check-in | 404 | Booking not found |

## 3. Đổi lịch và lịch sử (4.2)

Gửi POST /{id}/reschedule. Ví dụ cho lần đầu của #8 dùng `{"newDate":"2026-12-26","newStartTime":"07:00"}`. Tiền trong các bảng tính bằng VND.

| ID | newDate | newStartTime | HTTP | Kết quả |
|---|---|---|---:|---|
| 8 | 2026-12-26 | 07:00 | 200 | Phí 19.000, lần 1 |
| 8 | 2026-12-26 | 12:00 | 200 | Phí 37.000, lần 2, tổng 56.000 |
| 8 | 2026-12-27 | 13:00 | 409 | Reschedule limit reached |
| 5 | 2026-12-23 | 10:00 | 409 | Trùng HLV với #4 |
| 5 | 2026-12-23 | 10:30 | 200 | Nối tiếp #4, phí 22.000 |
| 7 | 2026-12-26 | 18:00 | 200 | Dùng lại giờ của #6 đã huỷ, phí 53.000 |
| 21 | 2027-01-06 | 16:30 | 200 | Đúng 7 ngày sau lịch cũ, phí 37.000 |
| 21 | 2027-01-06 | 17:00 | 200 | Phí 56.000, tổng 93.000 |
| 2 | 2026-12-32, 2026-12-22, 2027-01-01 | 07:00 | 400 từng lần | Ngày không tồn tại, trùng TODAY, vượt 7 ngày |
| 2 | 2026-12-24 | 18:00 | 400 | Trùng cả ngày và giờ hiện tại |
| 2 | 2026-12-25 | 07:15, 7:00, 23:30 | 400 từng lần | Sai phút, sai định dạng, ngoài giờ |
| 3, 6, 11, 14 | 2026-12-27 | 08:00 | 409 từng lần | Hôm nay, đã huỷ, đã tập, đã qua |
| 99999 | 2026-12-27 | 08:00 | 404 | Booking not found |

GET /8/history ngay sau lần đổi thứ ba bị từ chối trả 200 với đúng hai dòng. Truy vấn `SELECT * FROM reschedule_history` cũng có hai dòng ứng với booking_id 8.

| Ngày thực hiện | Lịch cũ | Lịch mới | Phí |
|---|---|---|---:|
| 2026-12-22 | 2026-12-25 19:00 | 2026-12-26 07:00 | 19.000 |
| 2026-12-22 | 2026-12-26 07:00 | 2026-12-26 12:00 | 37.000 |

## 4. Huỷ, vắng mặt và báo cáo (4.3)

Trước khi huỷ, GET /report?month=2026-11 trả 200. Tháng 2027-02 cũng trả 200 với cả ba loại đều bằng 0. GET /report thiếu month, month=2026-13 và month=2026-1 đều trả 400 với lỗi `month must be a valid YYYY-MM`.

Gửi POST /{id}/cancel với `{"cancelledBy":"MEMBER"}` hoặc `{"cancelledBy":"GYM"}`. Các ca thành công chuyển sang CANCELLED và có cancelledDate là 2026-12-22.

| ID | Bên huỷ / thao tác | HTTP | Kết quả |
|---|---|---:|---|
| 4 | MEMBER, trước 1 ngày | 200 | Phạt 66.000, hoàn 154.000 |
| 2 | MEMBER, trước 2 ngày | 200 | Phạt 75.000, hoàn 175.000 |
| 3 | MEMBER, đúng ngày | 200 | Phạt 150.000, hoàn 150.000 |
| 8 | MEMBER, trước 4 ngày | 200 | Phạt 0, hoàn 185.000, giữ phí đổi 56.000 |
| 9 | GYM | 200 | Phạt 0, hoàn 195.000 gồm 45.000 phí đổi |
| 10 | OTHER rồi thân rỗng `{}` | 400 cả hai | cancelledBy must be MEMBER or GYM |
| 1 | GYM sau khi đã check-in | 409 | Only BOOKED sessions can be changed |
| 99999 | GYM | 404 | Booking not found |
| 14 | MEMBER, quá ngày | 409 | Confirm a no-show for a past session |
| 14 | POST /14/no-show | 200 | MEMBER, phạt 250.000, hoàn 0 |
| 14, 10 | POST /{id}/no-show | 409 cả hai | Xác nhận lặp, buổi tương lai |

Sau huỷ, POST /3/check-in và POST /4/reschedule với ngày 2026-12-24 lúc 19:00 cùng trả 409. GET /report?month=2026-12 khi đó trả 200. Đối chiếu số liệu hai tháng theo ngày tập như sau.

| Tháng | Loại | Đã tập | Đã huỷ | Doanh thu |
|---|---|---:|---:|---:|
| 2026-11 | YOGA | 1 | 0 | 150.000 |
| 2026-11 | BOXING | 1 | 0 | 220.000 |
| 2026-11 | FITNESS | 0 | 1 | 150.000 |
| 2026-12 | YOGA | 2 | 3 | 471.000 |
| 2026-12 | BOXING | 0 | 3 | 391.000 |
| 2026-12 | FITNESS | 3 | 3 | 960.000 |

Kiểm tra đặt buổi bằng POST /api/bookings với trainerId 1, memberName QA, sessionDate 2026-12-22. Giờ 07:30 trùng #1 đã check-in nên trả 409. Đổi sang 08:00 trả 201, tạo #23 giá 185.000.

**Kiểm tra giao diện riêng.** Nạp lại dữ liệu mẫu, mở http://localhost:5173 bằng Chrome qua Playwright. Lọc BOOKED và YOGA được 1, 8, 9, 21. Check-in #1, đổi #8 sang 26/12 lúc 07:00. Sau tải lại, lịch sử còn một lần phí 19.000. Huỷ #9 do phòng tập hoàn 195.000, xác nhận #14 vắng phạt 250.000. Đặt buổi QA Web được #23. Báo cáo 11/2026 khớp bảng trên. Tải lại ở kích thước 390 × 844 vẫn thấy kết quả đã ghi. Không có lỗi hay cảnh báo trên Console trong lượt kiểm tra cuối ở 1440 × 900 và 390 × 844.

## 5. Phản biện sample-agent.diff (4.4)

| STT | Đoạn mã lỗi trong BookingService | Hậu quả khi chạy với dữ liệu mẫu | Cách sửa |
|---|---|---|---|
| 1 | `checkInBooking` dùng `findById(bookingId).orElse(null)` rồi gộp điều kiện booking bằng null với sai trạng thái để ném CONFLICT | Check-in #99999 trả 409 dù mã này không tồn tại. Lễ tân không phân biệt được mã sai với buổi đã tập. | Tìm buổi trước, trả 404 nếu thiếu. Chỉ kiểm tra trạng thái và ngày trên buổi tìm thấy, vi phạm trả 409. |
| 2 | `findByTrainerIdAndSessionDate(trainer.getId(), newDate)` rồi chỉ loại chính buổi đang đổi | Đổi #7 sang 26/12 lúc 18:00 bị chặn 409 vì #6 cùng HLV 6 đã huỷ vẫn được tính là bận. | Chỉ truy vấn BOOKED, CHECKED_IN. Loại id đang đổi và kiểm tra giao nhau với hai bất đẳng thức nghiêm ngặt. |
| 3 | `Math.round(booking.getPrice() * percent / 100 / 1000) * 1000` | Đổi #8 sang 07:00, phí 18.500 bị chia nguyên thành 18 trước khi làm tròn nên thu 18.000, thiếu 1.000. | Nhân ở kiểu long và cộng nửa đơn vị trước khi chia, dùng `((long) price * percent + 50_000) / 100_000 * 1_000` để được 19.000. |

## 6. Git, phạm vi sửa và build (4.5)

```text
> gradlew.bat build
BUILD SUCCESSFUL in 12s
5 actionable tasks: 2 executed, 3 up-to-date

> npm run build
> fitslot-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
transforming...
✓ 32 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.65 kB │ gzip:  0.44 kB
dist/assets/index-CgVBD5HO.css    2.83 kB │ gzip:  1.16 kB
dist/assets/index-i9bUIOwW.js   152.35 kB │ gzip: 49.20 kB
✓ built in 410ms
```

Gradle không có bộ kiểm thử JUnit trong dự án. Kết quả trên được kiểm tra qua API thật và Chrome. npm cảnh báo cấu hình môi trường min-release-age, lệnh build hoàn tất với mã thoát 0.

Kết quả tại commit 557b134, ngay trước khi bổ sung phần nhật ký này vào phiếu.

```text
> git log --oneline
557b134 docs: record API and browser evidence and review three sample patch defects
c6cf486 fix: prevent the hidden booking header from widening mobile screens
fc1a41c feat: handle cancellations and no-shows and display monthly revenue
999574f feat: validate rescheduling, round each fee and persist booking history
6c9bfa7 feat: sort and filter sessions and check in same-day bookings
52ce48b docs: define FitSlot rules, edge cases and verification plan
b4305b2 chore: import unmodified FitSlot starter kit for exam 03

> git diff --stat b4305b2 HEAD
 AGENTS.md                                          |   9 +
 PLAN.md                                            |   9 +
 SPEC.md                                            |  33 ++++
 .../com/fitslot/controller/BookingController.java  |  41 ++++-
 .../java/com/fitslot/model/RescheduleEntry.java    |  54 ++++++
 .../com/fitslot/repository/BookingRepository.java  |  23 ++-
 .../fitslot/repository/RescheduleRepository.java   |   9 +
 .../com/fitslot/repository/TrainerRepository.java  |   7 +
 .../java/com/fitslot/service/BookingService.java   | 154 +++++++++++++++-
 fitslot-booking/frontend/index.html                |   1 +
 fitslot-booking/frontend/src/App.jsx               | 201 ++++++++++++++++++---
 fitslot-booking/frontend/src/api/bookingsApi.js    |  19 +-
 fitslot-booking/frontend/src/styles.css            |  47 ++++-
 submission.md                                      | 184 ++++++++++++-------
 14 files changed, 684 insertions(+), 107 deletions(-)

> git status
On branch main
nothing to commit, working tree clean
```

Phạm vi thay đổi gồm tài liệu, phiếu nộp, backend xử lý buổi tập và giao diện React. Tệp sample-agent.diff và database/init.sql giữ nguyên. Không có .env, thư mục build, bộ nhớ đệm Gradle, node_modules hay đầu ra Vite trong lịch sử Git.
