# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 06
- **Họ và tên:** Lê Xuân Ánh
- **Lớp:** CNTT1
- **Link repository GitHub:** (chưa tạo — sẽ bổ sung sau khi tạo repo)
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

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Gia hạn và lịch sử)

Ghi các ca: thêm 1–2 ngày, thêm từ 3 ngày, không còn ngày vệ sinh, gia hạn lần 4, số ngày thêm sai, đơn quá hạn, xem lịch sử.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Trả xe và báo cáo)

Ghi các ca: trả trễ, vượt km, phí dịch vụ phải làm tròn xuống, trả sớm, km hoặc giờ trả sai, trả đơn chưa giao xe, trả muộn vài giờ (theo quyết định của bạn), báo cáo một tháng, báo cáo sai tham số.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | | | |
| 2 | | | |
| 3 | | | |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
(Dán kết quả tại đây)
```
