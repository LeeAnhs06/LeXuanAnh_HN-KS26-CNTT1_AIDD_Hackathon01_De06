# Specification — CarGo Rental (Hackathon 01, Đề 06)

Ngày hệ thống: `TODAY = 2026-12-18` (từ `CARGO_TODAY`). Số ngày thuê = `endDate − startDate + 1`. Hạn trả xe là 18:00 ngày `endDate`. Hai đơn giữ cùng một xe (`BOOKED`/`ON_TRIP`) phải cách nhau ít nhất 1 ngày trống.

## 1. Mục 4.1 — Phân trang, lọc loại xe, giao xe

### 1.1 Danh sách đơn `GET /api/bookings`

Tham số: `status` (tùy chọn), `carType` (tùy chọn, một trong `SEDAN`/`SUV`/`MPV`), `page` (mặc định 1), `size` (mặc định 10). Kết quả sắp xếp tăng dần theo `id` và gồm `bookings`, `page`, `size`, `totalItems`, `totalPages`; `totalItems`/`totalPages` đếm **sau** khi lọc `status` và `carType`.

- Trang `p` trả các đơn thứ `(p−1) × size + 1` đến `p × size` trong danh sách đã lọc. Ví dụ `?page=1&size=5` trả đơn #1–#5; `?page=5&size=5` trả #21, #22.
- `page < 1`, `size` ngoài khoảng 1–50, hoặc `page`/`size` không phải số nguyên (ví dụ `abc`, `1.5`) → `400`. `page` không có giới hạn trên.
- `page` lớn hơn số trang → `200` với `bookings` rỗng (ví dụ `?page=9999&size=5`), `totalItems`/`totalPages` vẫn đúng.
- `carType` khác `SEDAN`/`SUV`/`MPV` → `400`; `status` không hợp lệ → `400` như hiện trạng.

### 1.2 Giao xe `POST /api/bookings/{id}/pickup`

Chuyển đơn `BOOKED → ON_TRIP`.

- Mã đơn không tồn tại → `404`.
- Đơn không ở trạng thái `BOOKED` → `409`.
- Chỉ giao khi `0 ≤ TODAY − startDate ≤ 1`. Giao sớm hơn hoặc muộn hơn khoảng này → `409`.
- Thành công trả `{ "booking": ... }` với trạng thái `ON_TRIP`. Giao diện hiện nút Giao xe trên mỗi dòng `BOOKED`.

## 2. Mục 4.2 — Gia hạn và lịch sử

### 2.1 Gia hạn `POST /api/bookings/{id}/extend`

Body: `{ "extraDays": <số nguyên> }`. Ngày kết thúc mới = `endDate + extraDays`.

- `extraDays` thiếu, không phải số nguyên JSON (ví dụ `2.5`, `"3"`), nhỏ hơn 1 hoặc lớn hơn 10 → `400`.
- Mã đơn không tồn tại → `404`.
- Đơn không ở trạng thái `BOOKED` hoặc `ON_TRIP` (đã `RETURNED`/`CANCELLED`) → `409`.
- Đơn đã quá hạn trả (`endDate < TODAY`) → `409`. Đơn có `endDate = TODAY` chưa trễ, vẫn gia hạn được.
- Đơn đã gia hạn đủ 3 lần (`extensionCount >= 3`) → `409` cho lần thứ 4.
- Ngày vệ sinh: nếu cùng xe còn đơn giữ xe khác bắt đầu sau `endDate` hiện tại thì đơn đó phải bắt đầu từ ngày `newEndDate + 2` trở đi; không đủ → `409` và đơn giữ nguyên. (Đơn `CANCELLED`/`RETURNED` không giữ xe nên không chặn gia hạn.)

Phí gia hạn tính riêng cho từng lần theo giá ngày của xe: 2 ngày thêm đầu 100%/ngày, từ ngày thêm thứ 3 trở đi 75%/ngày. Ví dụ xe giá 800.000 thêm 7 ngày: `2 × 800.000 + 5 × 600.000 = 4.600.000`.

Khi thành công: `endDate` đổi thành ngày mới, `extensionCount` tăng 1, `extensionFee` cộng thêm phí lần này, đồng thời ghi một dòng vào bảng `booking_extensions(booking_id, old_end_date, new_end_date, added_days, fee, created_at)` với `created_at = TODAY`. API trả `{ "booking": ..., "fee": <phí lần này>, "history": [...] }`.

### 2.2 Xem lịch sử `GET /api/bookings/{id}`

Trả `{ "booking": ..., "history": [...] }` với toàn bộ lịch sử gia hạn của đơn xếp theo thứ tự tăng dần; mã đơn không tồn tại → `404`. Giao diện có nút Gia hạn (nhập số ngày thêm) và nơi xem lịch sử từng đơn; lịch sử lưu trong MySQL nên tải lại trang vẫn thấy.

## 3. Mục 4.3 — Trả xe và báo cáo tháng

### 3.1 Trả xe `POST /api/bookings/{id}/return`

Body: `{ "kmDriven": <số nguyên ≥ 0>, "returnTime": "HH:mm" }`.

- Thiếu trường, `kmDriven` không phải số nguyên JSON hoặc âm, `returnTime` không đúng mẫu `HH:mm` từ `00:00` đến `23:59` → `400`.
- Mã đơn không tồn tại → `404`. Đơn không ở trạng thái `ON_TRIP` → `409`.
- Số ngày trễ theo lịch: `TODAY − endDate` khi `TODAY` qua `endDate`, còn lại là 0; khi đã sang ngày sau `endDate` chỉ đếm theo ngày, không xét giờ trả.
- Trả trước ngày kết thúc: số ngày trễ là 0 và không hoàn tiền thuê.
- `lateFee = số ngày trễ × 150% × giá ngày` (gồm ngày trễ theo quyết định ở mục 4 bên dưới).
- Km miễn phí = số ngày thuê theo `endDate` hiện tại × 250; `extraKmFee = max(0, kmDriven − km miễn phí) × 4000`.
- `subtotal = rentalFee + extensionFee + lateFee + extraKmFee`.
- `serviceFee = 4% × subtotal` làm tròn xuống đến hàng nghìn; `totalAmount = subtotal + serviceFee`.
- Khi thành công ghi `lateFee`, `kmDriven`, `extraKmFee`, `serviceFee`, `totalAmount`, `returnTime`, `returned_date = TODAY`, trạng thái `RETURNED`; API trả `{ "booking": ..., "subtotal": ..., "lateDays": ... }`.
- Đơn đã `RETURNED` không giao xe và không gia hạn được nữa (`409` ở mục 1.2 và 2.1).

### 3.2 Quyết định tự chọn: trả xe đúng ngày `endDate` nhưng sau 18:00

**Câu hỏi.** Hệ thống đã gửi `returnTime` thật khi trả xe. Nếu `TODAY` đúng bằng `endDate` nhưng khách trả lúc 19:00 (sau hạn 18:00 vài giờ), có tính thêm ngày trễ không?

**Quyết định.** Có tính thêm đúng 1 ngày trễ khi `TODAY == endDate` và `returnTime > 18:00`. Lúc đó `lateFee` được cộng thêm `150% × giá ngày` cho ngày trễ này. Trả lúc 18:00 hoặc sớm hơn trong ngày `endDate` thì không tính thêm (`18:00` đúng hạn: 0 ngày).

- Trường hợp đã trả lời ở quy tắc gốc vẫn giữ nguyên: nếu `TODAY > endDate`, số ngày trễ tính theo chênh lệch ngày (`TODAY − endDate`), không cộng thêm vì giờ trả. Nếu `TODAY < endDate` (trả sớm), giờ trả sau 18:00 không tạo ngày trễ.
- Km miễn phí vẫn tính theo số ngày thuê đến `endDate` hiện tại, không cộng thêm ngày trễ theo giờ.

**Lý do.** Đề đã quy định nền tảng "Hạn trả xe là 18:00 ngày `endDate`". Trả sau 18:00 nghĩa là xe còn bị giữ qua thời điểm bàn giao hợp đồng; tính thêm một ngày trễ ở mức 150% thống nhất với cách tính trễ nguyên ngày, tránh việc trả muộn cả buổi tối lẫn sang ngày hôm sau bị xử lý khác nhau một cách tùy tiện.

**Ca kiểm.**

- Đơn #4 có `endDate = 2026-12-18 = TODAY`, xe Toyota Fortuner giá 1.200.000/ngày, đang `ON_TRIP`. Trả lúc `19:00`, `kmDriven = 600`: ngày trễ theo giờ = 1 nên `lateFee = 1.800.000`; km miễn phí `4 × 250 = 1000` nên `extraKmFee = 0`; `subtotal = 4.800.000 + 0 + 1.800.000 + 0 = 6.600.000`; `serviceFee = 264.000`; `totalAmount = 6.864.000`.
- Cùng đơn đó nếu trả lúc `18:00`: không có ngày trễ theo giờ, `lateFee = 0`, `subtotal = 4.800.000`, `serviceFee = 192.000`, `totalAmount = 4.992.000`.

### 3.3 Báo cáo tháng `GET /api/reports/monthly?month=YYYY-MM`

- Thiếu `month`, hoặc sai định dạng/không phải tháng hợp lệ (ví dụ `2026-13`, `11-2026`) → `400`.
- Chỉ đếm đơn `RETURNED` có `returned_date` thuộc tháng được hỏi; không xét `endDate`.
- Trả về đủ 3 loại `SEDAN`, `SUV`, `MPV` (loại không có đơn vẫn hiện với giá trị 0), mỗi loại gồm số đơn đã trả và doanh thu (tổng `totalAmount`), kèm tổng số đơn và tổng doanh thu của tháng:

```json
{
  "month": "2026-11",
  "byCarType": {
    "SEDAN": { "returnedCount": 2, "revenue": 6812000 },
    "SUV": { "returnedCount": 1, "revenue": 10608000 },
    "MPV": { "returnedCount": 1, "revenue": 2496000 }
  },
  "totalReturnedCount": 4,
  "totalRevenue": 19916000
}
```

- Giao diện có chỗ chọn tháng và xem báo cáo theo đúng cấu trúc trên.

## 4. Trường hợp biên và phạm vi không làm

Trường hợp biên đã xử lý: `page` vượt số trang; khi lọc không còn đơn nào (`totalItems = 0`, `totalPages = 0`, danh sách rỗng); `size` ở cận 1 và 50; giao xe ở cận `TODAY − startDate` = 0, 1 và ngoài khoảng; gia hạn khi `endDate = TODAY`; đơn giữ xe tiếp theo bắt đầu đúng `newEndDate + 2` (được) và `newEndDate + 1` (bị chặn); gia hạn lần thứ 3 (được) và lần thứ 4 (bị chặn); trả xe đúng 18:00 và 18:01; km đúng bằng km miễn phí (phí vượt km = 0); tháng báo cáo không có đơn nào.

Phạm vi **không** làm: hủy đơn, sửa/xóa xe hoặc đơn, đăng nhập/phân quyền, thanh toán thật, gửi thông báo, dùng ngày giờ thật của máy thay `TODAY`, hoàn tiền khi trả sớm, và mọi chức năng ngoài mục 4.1–4.3. Các chức năng có sẵn (danh sách xe, tạo đơn, lọc trạng thái) giữ nguyên hành vi.
