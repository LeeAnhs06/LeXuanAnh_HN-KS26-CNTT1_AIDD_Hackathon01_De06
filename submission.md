# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 06
- **Họ và tên:** Lê Xuân Ánh
- **Lớp:** CNTT1
- **Link repository GitHub:** https://github.com/LeeAnhs06/LeXuanAnh_HN-KS26-CNTT1_AIDD_Hackathon01
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** Java OpenJDK 17.0.18, Node.js v22.19.0 (npm 11.19.0)

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp trả xe muộn vài giờ (mục 4.3):

```text
PROJECT_CONVENTIONS.md  — quy ước dự án cho agent
SPECIFICATION.md        — đặc tả nghiệp vụ (mục 4.1, 4.2, 4.3), trường hợp biên và phạm vi không làm
PLAN.md                 — kế hoạch chia bước, mỗi bước có cách kiểm chạy thật

Quyết định tự chọn về trả xe đúng ngày endDate nhưng sau 18:00 nằm trong
SPECIFICATION.md, mục 3.2 "Quyết định tự chọn: trả xe đúng ngày endDate sau 18:00".
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Phân trang, lọc theo loại xe, giao xe)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: trang 1 và trang cuối với `size=5`, `page=0`, loại xe sai, giao xe chưa tới ngày, giao xe đơn không tồn tại).

Chạy trên MySQL vừa nạp `database/init.sql` (8 xe, 22 đơn), Backend cổng 8080. Các lệnh rút gọn bằng `curl.exe`/PowerShell `Invoke-RestMethod` tới cùng các endpoint giao diện gọi:

```shell
curl "http://localhost:8080/api/bookings?page=1&size=5"
curl "http://localhost:8080/api/bookings?page=5&size=5"
curl "http://localhost:8080/api/bookings?page=9999&size=5"
curl "http://localhost:8080/api/bookings?carType=SEDAN&page=1&size=5"
curl "http://localhost:8080/api/bookings?status=BOOKED&carType=SUV&page=1&size=5"
curl "http://localhost:8080/api/bookings?page=0&size=5"
curl "http://localhost:8080/api/bookings?page=1&size=51"
curl "http://localhost:8080/api/bookings?page=1&size=abc"
curl "http://localhost:8080/api/bookings?carType=XXX"
curl -X POST http://localhost:8080/api/bookings/2/pickup
curl -X POST http://localhost:8080/api/bookings/10/pickup
curl -X POST http://localhost:8080/api/bookings/4/pickup
curl -X POST http://localhost:8080/api/bookings/9999/pickup
curl -X POST http://localhost:8080/api/bookings/1/pickup
curl -X POST http://localhost:8080/api/bookings/3/pickup
```

```text
page1_size5 => ids=[1,2,3,4,5] page=1 size=5 totalItems=22 totalPages=5
page5_size5 => ids=[21,22] page=5 size=5 totalItems=22 totalPages=5
page9999_size5 => ids=[] page=9999 size=5 totalItems=22 totalPages=5
SEDAN_page1_size5 => ids=[1,2,3,11,12] page=1 size=5 totalItems=8 totalPages=2
BOOKED+SUV_size5 => ids=[5,10,13,14] page=1 size=5 totalItems=4 totalPages=1
page=0 => HTTP 400 {"error":"page must be 1 or more"}
size=0 => HTTP 400 {"error":"size must be 1 or more"}
size=51 => HTTP 400 {"error":"size must be between 1 and 50"}
size=abc => HTTP 400 {"error":"size must be a whole number"}
carType=XXX => HTTP 400 {"error":"Invalid carType filter"}
pickup #2 (chua toi ngay bat dau 12-19) => HTTP 409
pickup #10 (bat dau 12-15, qua 1 ngay) => HTTP 409
pickup #4 (da ON_TRIP) => HTTP 409 {"error":"Only BOOKED bookings can be picked up"}
pickup #9999 => HTTP 404 {"error":"Booking not found"}
pickup #1 (bat dau 12-18 = TODAY) => HTTP 200 {"booking":{...,"id":1,"status":"ON_TRIP",...}}
pickup #3 (bat dau 12-17 = TODAY-1) => HTTP 200 {"booking":{...,"id":3,"status":"ON_TRIP",...}}
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Gia hạn và lịch sử)

Ghi các ca: thêm 1–2 ngày, thêm từ 3 ngày, không còn ngày vệ sinh, gia hạn lần 4, số ngày thêm sai, đơn quá hạn, xem lịch sử.

Chạy trên MySQL vừa nạp lại `database/init.sql`:

```shell
curl -X POST http://localhost:8080/api/bookings/8/extend -H "Content-Type: application/json" -d "{}"
curl -X POST http://localhost:8080/api/bookings/8/extend -H "Content-Type: application/json" -d "{\"extraDays\":0}"
curl -X POST http://localhost:8080/api/bookings/8/extend -H "Content-Type: application/json" -d "{\"extraDays\":11}"
curl -X POST http://localhost:8080/api/bookings/8/extend -H "Content-Type: application/json" -d "{\"extraDays\":2.5}"
curl -X POST http://localhost:8080/api/bookings/8/extend -H "Content-Type: application/json" -d "{\"extraDays\":\"3\"}"
curl -X POST http://localhost:8080/api/bookings/9999/extend -H "Content-Type: application/json" -d "{\"extraDays\":2}"
curl -X POST http://localhost:8080/api/bookings/15/extend -H "Content-Type: application/json" -d "{\"extraDays\":2}"
curl -X POST http://localhost:8080/api/bookings/11/extend -H "Content-Type: application/json" -d "{\"extraDays\":2}"
curl -X POST http://localhost:8080/api/bookings/7/extend -H "Content-Type: application/json" -d "{\"extraDays\":1}"
curl -X POST http://localhost:8080/api/bookings/9/extend -H "Content-Type: application/json" -d "{\"extraDays\":1}"
curl -X POST http://localhost:8080/api/bookings/4/extend -H "Content-Type: application/json" -d "{\"extraDays\":2}"
curl -X POST http://localhost:8080/api/bookings/4/extend -H "Content-Type: application/json" -d "{\"extraDays\":1}"
curl -X POST http://localhost:8080/api/bookings/8/extend -H "Content-Type: application/json" -d "{\"extraDays\":7}"
curl http://localhost:8080/api/bookings/8
```

```text
extraDays thieu {} => HTTP 400 {"error":"extraDays is required"}
extraDays=0 => HTTP 400 {"error":"extraDays must be between 1 and 10"}
extraDays=11 => HTTP 400 {"error":"extraDays must be between 1 and 10"}
extraDays=2.5 => HTTP 400 {"error":"extraDays must be a whole number"}
extraDays="3" => HTTP 400 {"error":"extraDays must be a whole number"}
id=9999 => HTTP 404 {"error":"Booking not found"}
#15 RETURNED => HTTP 409 {"error":"Only BOOKED or ON_TRIP bookings can be extended"}
#11 CANCELLED => HTTP 409 {"error":"Only BOOKED or ON_TRIP bookings can be extended"}
#7 ON_TRIP nhung endDate 2026-12-14 < TODAY => HTTP 409 {"error":"Booking is overdue; return the car instead of extending"}
#9 da extensionCount=3 => HTTP 409 {"error":"Maximum extension limit (3) reached"}
#4 them 2 ngay (het ngay ve sinh vi #5 bat dau 12-21) => HTTP 409
#4 them 1 ngay => HTTP 200 id=4 end=2026-12-19 count=1 extFee=1200000 fee=1200000
  history=[2026-12-18->2026-12-19 +1d fee=1200000 at=2026-12-18]
#8 them 7 ngay => HTTP 200 id=8 end=2026-12-30 count=1 extFee=4600000 fee=4600000
  history=[2026-12-23->2026-12-30 +7d fee=4600000 at=2026-12-18]
#8 them 1 ngay (lan 2) => HTTP 200 end=2026-12-31 count=2 extFee=5400000 fee=800000 historyCount=2
#8 them 1 ngay (lan 3) => HTTP 200 end=2027-01-01 count=3 extFee=6200000 fee=800000 historyCount=3
#8 them 1 ngay (lan 4) => HTTP 409 {"error":"Maximum extension limit (3) reached"}
GET /api/bookings/8 => end=2027-01-01 count=3 historyCount=3
  2026-12-23->2026-12-30 +7d fee=4600000 at=2026-12-18
  2026-12-30->2026-12-31 +1d fee=800000 at=2026-12-18
  2026-12-31->2027-01-01 +1d fee=800000 at=2026-12-18
```

Kiểm tra trực tiếp MySQL `booking_extensions` sau các ca trên có 4 dòng: đơn #4 một dòng (2026-12-18 → 2026-12-19, phí 1200000) và đơn #8 ba dòng như trên, nên tải lại trang vẫn xem được lịch sử từ Backend.

---

## 4. Bằng chứng chạy thật – mục 4.3 (Trả xe và báo cáo)

Ghi các ca: trả trễ, vượt km, phí dịch vụ phải làm tròn xuống, trả sớm, km hoặc giờ trả sai, trả đơn chưa giao xe, trả muộn vài giờ (theo quyết định của bạn), báo cáo một tháng, báo cáo sai tham số.

Chạy trên MySQL vừa nạp lại `database/init.sql`; báo cáo tháng được kiểm trước khi trả thêm các đơn #4, #6, #9, rồi nạp lại dữ liệu sạch để kiểm ca trả đúng 18:00:

```shell
curl "http://localhost:8080/api/reports/monthly?month=2026-11"
curl "http://localhost:8080/api/reports/monthly?month=2026-12"
curl "http://localhost:8080/api/reports/monthly?month=2026-10"
curl "http://localhost:8080/api/reports/monthly?month=2026-13"
curl "http://localhost:8080/api/reports/monthly?month=11-2026"
curl "http://localhost:8080/api/reports/monthly"
curl -X POST http://localhost:8080/api/bookings/6/return -H "Content-Type: application/json" -d "{\"returnTime\":\"09:00\"}"
curl -X POST http://localhost:8080/api/bookings/6/return -H "Content-Type: application/json" -d "{\"kmDriven\":100}"
curl -X POST http://localhost:8080/api/bookings/6/return -H "Content-Type: application/json" -d "{\"kmDriven\":-5,\"returnTime\":\"09:00\"}"
curl -X POST http://localhost:8080/api/bookings/6/return -H "Content-Type: application/json" -d "{\"kmDriven\":1.5,\"returnTime\":\"09:00\"}"
curl -X POST http://localhost:8080/api/bookings/6/return -H "Content-Type: application/json" -d "{\"kmDriven\":\"1029\",\"returnTime\":\"09:00\"}"
curl -X POST http://localhost:8080/api/bookings/6/return -H "Content-Type: application/json" -d "{\"kmDriven\":100,\"returnTime\":\"24:00\"}"
curl -X POST http://localhost:8080/api/bookings/6/return -H "Content-Type: application/json" -d "{\"kmDriven\":100,\"returnTime\":\"9:00\"}"
curl -X POST http://localhost:8080/api/bookings/2/return -H "Content-Type: application/json" -d "{\"kmDriven\":100,\"returnTime\":\"09:00\"}"
curl -X POST http://localhost:8080/api/bookings/9999/return -H "Content-Type: application/json" -d "{\"kmDriven\":100,\"returnTime\":\"09:00\"}"
curl -X POST http://localhost:8080/api/bookings/6/return -H "Content-Type: application/json" -d "{\"kmDriven\":1029,\"returnTime\":\"09:00\"}"
curl -X POST http://localhost:8080/api/bookings/4/return -H "Content-Type: application/json" -d "{\"kmDriven\":600,\"returnTime\":\"19:00\"}"
curl -X POST http://localhost:8080/api/bookings/9/return -H "Content-Type: application/json" -d "{\"kmDriven\":1000,\"returnTime\":\"10:00\"}"
```

```text
month=2026-11 => HTTP200 SEDAN=2/6812000 SUV=1/10608000 MPV=1/2496000 total=4/19916000
month=2026-12 => HTTP200 SEDAN=1/3900000 SUV=1/4888000 MPV=1/8580000 total=3/17368000
month=2026-10 => HTTP200 SEDAN=0/0 SUV=0/0 MPV=0/0 total=0/0
month=2026-13 => HTTP 400 {"error":"month must be YYYY-MM"}
month=11-2026 => HTTP 400 {"error":"month must be YYYY-MM"}
thieu month => HTTP 400 {"error":"month must be YYYY-MM"}
kmDriven thieu => HTTP 400 {"error":"kmDriven is required"}
returnTime thieu => HTTP 400 {"error":"returnTime is required"}
kmDriven=-5 => HTTP 400 {"error":"kmDriven must be 0 or more"}
kmDriven=1.5 => HTTP 400 {"error":"kmDriven must be a whole number"}
kmDriven="1029" => HTTP 400 {"error":"kmDriven must be a whole number"}
returnTime=24:00 => HTTP 400 {"error":"returnTime must be HH:mm between 00:00 and 23:59"}
returnTime=9:00 => HTTP 400 {"error":"returnTime must be HH:mm between 00:00 and 23:59"}
tra don #2 dang BOOKED => HTTP 409 {"error":"Only ON_TRIP bookings can be returned"}
tra id=9999 => HTTP 404 {"error":"Booking not found"}
tra #6 kmDriven=1029 returnTime=09:00 =>
  HTTP 200 status=RETURNED rental=4000000 ext=0 lateFee=1500000 km=1029 extraKmFee=116000
  service=224000 subtotal=5616000 lateDays=1 total=5840000 returned=2026-12-18 time=09:00
tra #4 luc 19:00 dung ngay endDate (quyet dinh tu chon muc 3.2 trong SPECIFICATION.md) =>
  HTTP 200 status=RETURNED lateDays=1 lateFee=1800000 extraKmFee=0 service=264000
  subtotal=6600000 total=6864000 returned=2026-12-18 time=19:00
tra #9 som (endDate 2026-12-22, da gia han 3 lan) kmDriven=1000 returnTime=10:00 =>
  HTTP 200 status=RETURNED rental=4500000 ext=6000000 lateFee=0 extraKmFee=0 service=420000
  subtotal=10500000 lateDays=0 total=10920000 returned=2026-12-18 time=10:00
```

Sau ca trả #6: gia hạn #6 → `409`, giao xe #6 → `409` (đơn đã `RETURNED`). Báo cáo `2026-12` sau các ca trả #4, #6, #9 đổi thành tổng `6/40992000` đúng vì 3 đơn này có `returned_date = 2026-12-18`.

Ca biên đúng 18:00 (chạy sau khi nạp lại `init.sql` sạch): trả #4 với `kmDriven=600`, `returnTime=18:00` → `HTTP 200 lateDays=0 lateFee=0 service=192000 subtotal=4800000 total=4992000`, đúng quyết định đã ghi.

Chức năng có sẵn vẫn đúng trên dữ liệu mẫu: tạo đơn xe 1, 2026-12-28 → 2026-12-29 trả `HTTP 201 id=23 rentalFee=1400000 status=BOOKED`; tạo đơn xe 1 bắt đầu 2026-12-21 (sát đơn #1 kết thúc 12-20, thiếu ngày vệ sinh) trả `HTTP 409`.

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `fee += (int) Math.round(dailyRate * percentForAddedDay(addedDays) / 100.0);` trong `calculateExtensionFee` — dùng `addedDays` thay cho biến vòng lặp `day` | Phí bị sai khi `addedDays >= 3` vì mọi ngày đều bị tính theo phần trăm của tổng số ngày thêm. Ví dụ đơn #8 giá 800.000/ngày, `extraDays=7`: mã lỗi tính `7 × 600.000 = 4.200.000`, trong khi đúng phải là `2 × 800.000 + 5 × 600.000 = 4.600.000` (thiếu 400.000). Thêm 1–2 ngày không lộ lỗi vì cả hai ngày đầu đều 100%. | Tính phần trăm theo từng ngày của vòng lặp: `percentForAddedDay(day)`, không phải `percentForAddedDay(addedDays)`. |
| 2 | `long daysSinceStart = ChronoUnit.DAYS.between(today, booking.getStartDate());` trong `pickUpCar` — đối số bị đảo ngược, tính `startDate − TODAY` thay vì `TODAY − startDate` | Đơn #3 bắt đầu 2026-12-17 (hôm qua, được giao) cho kết quả `-1` nên bị chặn `409` sai. Ngược lại đơn #2 bắt đầu 2026-12-19 (chưa tới ngày) cho kết quả `1` nên lại được giao xe sớm sai quy định. Chỉ đơn #1 bắt đầu đúng hôm nay (`0`) là chạy đúng tình cờ. | Đổi thứ tự đối số: `ChronoUnit.DAYS.between(booking.getStartDate(), today)` rồi mới so sánh `0 ≤ kết quả ≤ 1`. |
| 3 | `Booking booking = bookingRepository.findById(bookingId).get();` trong `extendBooking` — gọi `.get()` trên `Optional` mà không kiểm tra tồn tại | Gọi gia hạn cho mã không có, ví dụ `POST /api/bookings/9999/extend` với `{"extraDays":2}`, sẽ ném `NoSuchElementException` không được `GlobalExceptionHandler` xử lý nên trả HTTP 500, thay vì HTTP 404 theo quy định. | Dùng `findById(bookingId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"))` (như hàm `findBooking` đã có trong cùng đoạn mã), để mã không tồn tại trả `{ "error": ... }` với 404. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

Ảnh chụp dưới đây thực hiện tại HEAD `ca1d6cd`; commit sau đó chỉ cập nhật chính tệp `submission.md` này (mục 6), không sửa thêm mã nguồn:

```text
$ git log --oneline
ca1d6cd style: refresh frontend UI and ignore IDE bin output
463f544 docs: add GitHub repository link
05fd3ee docs: real run evidence, diff review and submission
708cde3 feat: car return fees and monthly report
6490c69 feat: paid extension with history in MySQL and UI
4baa4fe feat: fix pagination, car type filter and pickup
96d142e docs: project conventions, specification and plan
d8e9230 Initial commit: original starter-kit unmodified

$ git diff --stat=140 d8e9230 HEAD
 PLAN.md                                                                                 |  55 ++++++
 PROJECT_CONVENTIONS.md                                                                  |  57 ++++++
 SPECIFICATION.md                                                                        | 104 +++++++++++
 cargo-rental/.gitignore                                                                 |   2 +
 cargo-rental/backend/src/main/java/com/cargo/controller/BookingController.java          |  36 +++-
 cargo-rental/backend/src/main/java/com/cargo/controller/ReportController.java           |  20 ++
 cargo-rental/backend/src/main/java/com/cargo/dto/ExtendBookingRequest.java              |  11 ++
 cargo-rental/backend/src/main/java/com/cargo/dto/ReturnBookingRequest.java               |  18 +++
 cargo-rental/backend/src/main/java/com/cargo/model/BookingExtension.java                |  51 +++++
 cargo-rental/backend/src/main/java/com/cargo/repository/BookingExtensionRepository.java |   9 +
 cargo-rental/backend/src/main/java/com/cargo/service/BookingService.java                | 287 +++++++++++++++++++++++++++-
 cargo-rental/frontend/index.html                                                        |   3 +
 cargo-rental/frontend/src/App.jsx                                                       | 391 ++++++++++++++++++++++++++++++++------
 cargo-rental/frontend/src/api/bookingsApi.js                                            |  36 +++-
 cargo-rental/frontend/src/styles.css                                                    | 447 +++++++++++++++++++++++++++++++++++++++++---
 submission.md                                                                           | 192 +++++++++++++++++--
 16 files changed, 1609 insertions(+), 110 deletions(-)

$ git status --short
(sach sau commit cuoi - khong co dong nao)

$ npm run build   (trong cargo-rental/frontend/)
> cargo-frontend@1.0.0 build
> vite build
✓ 32 modules transformed.
dist/index.html                   0.68 kB │ gzip:  0.39 kB
dist/assets/index-BcNpl6zn.css    6.02 kB │ gzip:  1.90 kB
dist/assets/index-b4vvDuRk.js   153.42 kB │ gzip: 48.97 kB
✓ built in 531ms
```

Nhận xét phạm vi sửa: thay đổi chỉ nằm trong `BookingService`/`BookingController`, thêm `ReportController`, hai DTO mới, entity + repository lịch sử gia hạn, bốn tệp frontend (`index.html`, `App.jsx`, `bookingsApi.js`, `styles.css`), `.gitignore` (thêm bỏ qua thư mục build của IDE), ba tệp tài liệu chuẩn bị và `submission.md`. Không sửa `sample-agent.diff`, `database/init.sql`, cấu hình chạy hay các model/DTO có sẵn khác; `.env`, thư mục build và `node_modules` không nằm trong git.
