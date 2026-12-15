# Báo cáo Lỗi (Bug Reports) - Hệ thống UniPortal

| Bug ID | Test Case liên quan | Tiêu đề lỗi | Mức độ nghiêm trọng (Severity) | Mức độ ưu tiên (Priority) | Trạng thái | Người phát hiện |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **BUG-01** | `UN-TC-5` | Hệ thống không hiển thị thông báo lỗi đúng quy định khi tải lên ảnh đại diện vượt quá 10MB | Major (Nghiêm trọng) | Medium (Trung bình) | Open | Do Trung Hieu |
| **BUG-02** | `UN-TC-18` | Hệ thống không chặn hoặc cho phép nhập điểm ngoài khoảng hợp lệ `[0, 10]` | Major (Nghiêm trọng) | High (Cao) | Open | Do Trung Hieu |
| **BUG-03** | `UN-TC-6` | Chức năng khôi phục mật khẩu qua email chưa thể thực thi do thiếu cấu hình SMTP | Minor (Nhỏ) | Medium (Trung bình) | Blocked | Do Trung Hieu |
| **BUG-04** | `UN-TC-20` | Chức năng gửi thông báo đào tạo hàng loạt qua Email chưa hoạt động | Minor (Nhỏ) | Medium (Trung bình) | Blocked | Do Trung Hieu |

---

## Chi tiết lỗi BUG-01

* **Mã Test Case:** `UN-TC-5` – Tải lên ảnh đại diện vượt quá dung lượng cho phép (`GlobalUploadExceptionHandler`)
* **Môi trường kiểm thử:** `https://uniportal-sg.onrender.com/sv/profile` (Tài khoản: `A51294`)
* **Các bước tái hiện:**
  1. Đăng nhập tài khoản Sinh viên (`A51294`) và mở trang Hồ sơ cá nhân (`/sv/profile`).
  2. Chọn tệp ảnh có dung lượng vượt quá 10MB (`large_avatar.png` - 15MB).
  3. Nhấn nút **Cập nhật ảnh đại diện**.
* **Kết quả thực tế:** Trình duyệt gặp lỗi ngắt kết nối hoặc không hiển thị thông báo lỗi thân thiện trên trang hồ sơ.
* **Kết quả mong đợi:** Hệ thống bắt ngoại lệ vượt dung lượng và hiển thị cảnh báo lỗi rõ ràng ngay trên giao diện người dùng.

---

## Chi tiết lỗi BUG-02

* **Mã Test Case:** `UN-TC-18` – Kiểm tra nhập điểm ngoài khoảng cho phép (`< 0` hoặc `> 10`)
* **Môi trường kiểm thử:** `https://uniportal-sg.onrender.com/gv/grades` (Tài khoản: `GV001`)
* **Các bước tái hiện:**
  1. Đăng nhập tài khoản Giảng viên (`GV001`) và mở trang Nhập điểm (`/gv/grades`).
  2. Nhập giá trị điểm lớn hơn 10 (`12.5`) hoặc số âm (`-2`).
  3. Nhấn nút **Lưu bảng điểm**.
* **Kết quả thực tế:** Hệ thống không hiển thị cảnh báo kiểm tra hợp lệ đầu vào hoặc cho phép lưu điểm ngoài khoảng.
* **Kết quả mong đợi:** Hệ thống chặn thao tác lưu dữ liệu và yêu cầu nhập điểm trong khoảng `[0, 10]`.

---

## Chi tiết các trường hợp Blocked (BUG-03 & BUG-04)

* **Mã Test Case:** `UN-TC-6` (Khôi phục mật khẩu qua email) và `UN-TC-20` (Gửi thông báo cảnh báo đào tạo qua email).
* **Nguyên nhân:** Môi trường triển khai miễn phí trên Render chưa tích hợp máy chủ gửi email (SMTP Server), dẫn đến hai kịch bản liên quan đến email không thể thực thi hoàn tất.
