# Project Conventions — CarGo Rental

## 1. Phạm vi và công nghệ

- Backend: Java 17, Spring Boot 3, Spring Data JPA, cổng 8080.
- Frontend: React 18 + Vite, cổng 5173.
- Database: MySQL 8, database `cargo_db`.
- Ngày nghiệp vụ hiện tại luôn lấy từ `CARGO_TODAY` trong `cargo-rental/.env` (hiện tại `2026-12-18`). Không dùng ngày thật của máy cho các trường hợp nghiệp vụ.
- Backend chạy từ thư mục `backend/` bằng `.\gradlew.bat bootRun`; frontend chạy từ `frontend/` bằng `npm run dev` sau `npm install`.
- Không sửa giá trị `CARGO_TODAY`, không sửa `sample-agent.diff`, không sửa dữ liệu đầu vào của `database/init.sql` để né trường hợp kiểm thử.

## 2. Quy ước đặt tên

- Mọi file, class, biến, hàm, bảng, cột mới dùng tiếng Anh có nghĩa, ví dụ: `BookingExtension`, `booking_extensions`, `old_end_date`, `newEndDate`, `calculateExtensionFee`, `monthlyReport`.
- API thuộc từng nghiệp vụ đặt theo động từ rõ ràng: `/pickup`, `/extend`, `/return`, `/reports/monthly`.
- Không hard-code id xe/đơn, ngày tháng, giá ngày hay số tiền của dữ liệu mẫu trong code nghiệp vụ. Mọi kết quả phải suy ra từ dữ liệu trong MySQL và `TODAY`.

## 3. Quy ước API và lỗi

- Lỗi luôn trả JSON dạng `{ "error": "..." }`.
- `400`: dữ liệu đầu vào sai (kiểu, định dạng, khoảng giá trị).
- `404`: mã đơn không tồn tại hoặc không phải số để tạo thành một mã đơn hợp lệ.
- `409`: vi phạm trạng thái hoặc quy tắc nghiệp vụ (trạng thái không phù hợp, quá hạn, vượt số lần gia hạn, hết ngày vệ sinh, giao xe sai thời điểm).
- Thứ tự kiểm tra khi có nhiều lỗi cùng lúc: kiểm tra định dạng/kiểu dữ liệu đầu vào (`400`) trước, sau đó kiểm tra tồn tại (`404`), rồi kiểm tra trạng thái/quy tắc (`409`). Các ca kiểm trong đề được thiết kế để kiểm từng nguyên nhân riêng lẻ.
- Tham số phân trang nhận dạng chuỗi rồi tự phân tích để `page=0`, `size=51`, `size=abc`, `size=1.5` đều trả `400` dạng `{ "error": ... }`, thay vì lỗi mặc định của framework.
- `extraDays` và `kmDriven` nhận bằng `JsonNode` để phân biệt số nguyên JSON với `2.5`, `"3"`, `true`: chỉ chấp nhận số nguyên JSON (`isIntegralNumber`). `returnTime` phải là chuỗi đúng mẫu `HH:mm` 24 giờ.

## 4. Quy ước tính tiền

- Tiền lưu bằng số nguyên VND; khi nhân phần trăm dùng `long` trung gian rồi chuyển về `int` đã kiểm tra trong khoảng dữ liệu thực tế.
- Phí gia hạn: 2 ngày thêm đầu tính 100% giá ngày của từng lần gia hạn, từ ngày thứ 3 tính 75%. Nếu 75% giá ngày không chia hết cho 4 thì phần tiền của các ngày giảm giá được làm tròn xuống số tiền nguyên VND (truncation). Dữ liệu mẫu đều chia hết.
- Phí trễ: `lateDays × 150% × giá ngày`, làm tròn xuống thành số nguyên VND nếu không chia hết.
- Phí vượt km: `max(0, kmDriven − rentalDays × 250) × 4000`, trong đó `rentalDays` tính theo `startDate` đến `endDate` hiện tại (đã gồm các lần gia hạn), đếm cả hai đầu.
- `subtotal = rentalFee + extensionFee + lateFee + extraKmFee`.
- `serviceFee = floor(4% × subtotal / 1000) × 1000` (làm tròn xuống đến hàng nghìn).
- `totalAmount = subtotal + serviceFee`.

## 5. Quy ước dữ liệu

- Bảng lịch sử gia hạn tự thiết kế: `booking_extensions(id, booking_id, old_end_date, new_end_date, added_days, fee, created_at)`. `created_at` là `TODAY` của hệ thống, không phải ngày thật của máy.
- JPA dùng `ddl-auto=update` để tự tạo bảng mới. Lưu ý: chạy lại `database/init.sql` sẽ xóa toàn bộ `cargo_db` (kể cả bảng lịch sử) — phải dừng Backend trước khi nạp lại, nạp xong mới chạy Backend lại.
- Chỉ đơn `BOOKED` hoặc `ON_TRIP` giữ xe để xét ngày vệ sinh; `CANCELLED` và `RETURNED` không giữ xe, không chặn tạo đơn/gia hạn của đơn khác.
- Khi gia hạn hoặc trả xe thành công phải lưu thay đổi vào MySQL trong cùng một giao dịch; tải lại trang trình duyệt vẫn phải thấy dữ liệu.

## 6. Quy ước frontend

- Giữ nguyên các chức năng sẵn có: tạo đơn, lọc trạng thái, phân trang.
- Thêm lọc `carType`, nút Giao xe trên dòng `BOOKED`, ô nhập số ngày + nút Gia hạn trên dòng `BOOKED`/`ON_TRIP`, ô nhập km/giờ trả + nút Trả xe trên dòng `ON_TRIP`, nơi xem lịch sử gia hạn của từng đơn và khối báo cáo tháng.
- Mọi thao tác gọi API đều hiển thị kết quả lỗi từ `error` của Backend lên giao diện, không để lỗi đỏ trên Console.
- `npm run build` ở `frontend/` phải chạy không lỗi trước khi nộp.

## 7. Quy ước làm việc và Git

- Làm theo từng bước nhỏ đúng `PLAN.md`; mỗi bước chạy thật bằng `curl.exe` và/hoặc giao diện rồi mới chuyển bước.
- Commit đầu tiên là starter-kit chưa sửa. Sau đó commit theo tiến độ: tài liệu → mục 4.1 → mục 4.2 → mục 4.3 → bằng chứng/phản biện trong `submission.md`.
- Không bao giờ commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, `frontend/dist/`. Các thư mục này đã có trong `.gitignore`.
- Bằng chứng trong `submission.md` phải là lệnh và kết quả chạy thật trên mã đã nộp; không chép lời báo cáo của agent.
