# Plan — Chia bước triển khai và cách kiểm chứng

Nguyên tắc: mỗi bước làm xong phải chạy thật (`curl.exe` với Backend ở cổng 8080 và/hoặc thao tác giao diện ở cổng 5173) và đối chiếu kết quả với `SPECIFICATION.md` trước khi sang bước tiếp theo. Sau mỗi nhóm chức năng có một commit riêng.

## Bước 0 — Chuẩn bị

- Viết `PROJECT_CONVENTIONS.md`, `SPECIFICATION.md` (gồm quyết định trả sau 18:00) và `PLAN.md` này; điền thông tin cá nhân + đường dẫn tài liệu vào Mục 1 của `submission.md`.
- Kiểm: commit đầu là starter-kit chưa sửa; các tài liệu nêu rõ trường hợp biên, phạm vi không làm và cách kiểm của từng bước.
- Commit: `docs: project conventions, specification and plan`.

## Bước 1 — Mục 4.1: phân trang, lọc loại xe, giao xe

- Backend: sửa cách tính trang, validate `page`/`size`, thêm lọc `carType`, thêm `POST /api/bookings/{id}/pickup`.
- Frontend: thêm ô chọn loại xe và nút Giao xe trên dòng `BOOKED`.
- Kiểm bằng `curl.exe` trên dữ liệu mẫu mới nạp:
  - `?page=1&size=5` → đơn #1–#5; `?page=5&size=5` → #21, #22; `?page=9999&size=5` → `200`, danh sách rỗng.
  - `page=0`, `size=0`, `size=51`, `size=abc` → `400`; `carType=XXX` → `400`.
  - `carType=SEDAN&page=1&size=5` → `totalItems=8`, `totalPages=2`, đơn #1, #2, #3, #11, #12.
  - Giao xe #1 thành công (`ON_TRIP`); #2 (chưa tới ngày), #10 (quá 1 ngày), #4 (đã `ON_TRIP`) → `409`; id không tồn tại → `404`.
- Commit: `feat: fix pagination, car type filter and pickup`.

## Bước 2 — Mục 4.2: gia hạn có phí và lịch sử

- Backend: bảng `booking_extensions`, `POST /api/bookings/{id}/extend` (validate `extraDays` nguyên 1–10, trạng thái, quá hạn, tối đa 3 lần, ngày vệ sinh, phí 100%/75%), `GET /api/bookings/{id}` trả kèm `history`.
- Frontend: ô nhập số ngày + nút Gia hạn, vùng xem lịch sử từng đơn.
- Kiểm:
  - `extraDays` thiếu, `0`, `11`, `2.5`, `"3"` → `400`; id không tồn tại → `404`; đơn `RETURNED`/`CANCELLED` → `409`.
  - Đơn đã quá hạn (`endDate < TODAY`) → `409`; đơn đủ 3 lần (ví dụ #9) → `409`.
  - #4 thêm 2 ngày → `409` (hết ngày vệ sinh vì #5 bắt đầu 12-21); thêm 1 ngày → thành công, `endDate=2026-12-19`, phí 1.200.000.
  - #8 thêm 7 ngày → `endDate=2026-12-30`, `fee=4.600.000`, `extensionCount=1`, lịch sử có 1 dòng đúng ngày cũ/mới, số ngày, phí, ngày gia hạn; tải lại trang vẫn xem được lịch sử.
- Commit: `feat: paid extension with history in MySQL and UI`.

## Bước 3 — Mục 4.3: trả xe, phí dịch vụ, báo cáo tháng

- Backend: `POST /api/bookings/{id}/return` (validate `kmDriven`/`returnTime`, phí trễ kể cả quy tắc sau 18:00, phí vượt km, phí dịch vụ làm tròn xuống, tổng tiền), `GET /api/reports/monthly?month=YYYY-MM`.
- Frontend: ô nhập km/giờ trả + nút Trả xe trên dòng `ON_TRIP`, khối chọn tháng và xem báo cáo.
- Kiểm:
  - #6 với `kmDriven=1029`, `returnTime=09:00` → `lateFee=1.500.000`, `extraKmFee=116.000`, `subtotal=5.616.000`, `serviceFee=224.000`, `totalAmount=5.840.000`, trạng thái `RETURNED`.
  - `kmDriven` âm/thiếu/không nguyên, `returnTime=24:00` hoặc sai mẫu → `400`; trả đơn `BOOKED` → `409`; id không tồn tại → `404`.
  - #4 trả `19:00` đúng ngày `endDate` → thêm 1 ngày trễ, `lateFee=1.800.000`, `totalAmount=6.864.000` (theo quyết định mục 3.2 trong `SPECIFICATION.md`); đơn đã `RETURNED` không giao/gia hạn được nữa.
  - Báo cáo `month=2026-11` → SEDAN 2 đơn/6.812.000, SUV 1/10.608.000, MPV 1/2.496.000, tổng 4/19.916.000; `month=2026-10` → đủ 3 loại bằng 0; `month=2026-13` hoặc thiếu `month` → `400`.
- Commit: `feat: car return fees and monthly report`.

## Bước 4 — Kiểm tổng thể và build

- Chạy lại các chức năng có sẵn: tạo đơn hợp lệ (201), tạo đơn sát lịch xe (409), lọc theo trạng thái.
- `npm run build` ở `frontend/` không lỗi; mở giao diện thao tác 4.1–4.3 và tải lại trang, dữ liệu vẫn còn; Console không có lỗi đỏ.
- Commit nếu có sửa nhỏ sau kiểm tra: `fix: final integration checks`.

## Bước 5 — Phản biện mã agent và bằng chứng nộp bài

- Đọc `sample-agent.diff` (không sửa file), điền bảng 3 lỗi ở Mục 5 của `submission.md` với ví dụ bằng dữ liệu mẫu.
- Điền Mục 2–4 `submission.md` bằng lệnh và kết quả chạy thật của các bước trên (ca thành công và ca lỗi của 4.1, 4.2, 4.3); điền Mục 6 bằng `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status`, `npm run build`.
- Tự kiểm trước khi nộp: `git status` sạch; không có `.env`, thư mục build hay `node_modules` trong git; Backend chạy được bằng `gradlew` với `init.sql` gốc.
- Commit: `docs: real run evidence, diff review and submission`.
