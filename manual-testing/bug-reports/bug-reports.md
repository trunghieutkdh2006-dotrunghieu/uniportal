# Báo cáo Lỗi (Bug Reports) - Hệ thống UniPortal

| Bug ID | Test Case liên quan | Tiêu đề lỗi | Mức độ nghiêm trọng (Severity) | Mức độ ưu tiên (Priority) | Trạng thái | Người phát hiện |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **BUG-01** | `UN-TC-18` | Hệ thống không chặn hoặc cho phép nhập điểm ngoài khoảng hợp lệ `[0, 10]` | Major (Nghiêm trọng) | High (Cao) | Open | Do Trung Hieu |
| **BUG-02** | `UN-TC-20` | Chức năng gửi thông báo đào tạo hàng loạt qua Email chưa hoạt động (Blocked) | Minor (Nhỏ) | Medium (Trung bình) | Blocked | Do Trung Hieu |

---

## Chi tiết lỗi BUG-01

* **Mã Test Case:** `UN-TC-18` – Kiểm tra nhập điểm ngoài khoảng cho phép (`< 0` hoặc `> 10`)
* **Môi trường kiểm thử:** `https://uniportal-sg.onrender.com/gv/grades` (Tài khoản: `GV001`)
* **Các bước tái hiện (Steps to Reproduce):**
  1. Đăng nhập vào hệ thống bằng tài khoản Giảng viên (`GV001`).
  2. Truy cập mục **Lớp học phần** -> chọn **Nhập điểm** (`/gv/grades`).
  3. Nhập giá trị điểm lớn hơn 10 (ví dụ: `12.5`) hoặc số âm (ví dụ: `-2`).
  4. Nhấn nút **Lưu bảng điểm**.
* **Kết quả thực tế (Actual Result):** Hệ thống không hiển thị thông báo lỗi kiểm tra dữ liệu đầu vào hoặc cho phép lưu giá trị điểm không hợp lệ vào bảng điểm.
* **Kết quả mong đợi (Expected Result):** Hệ thống phải chặn thao tác lưu dữ liệu và hiển thị cảnh báo lỗi yêu cầu điểm nằm trong khoảng `[0, 10]`.

---

## Chi tiết lỗi BUG-02

* **Mã Test Case:** `UN-TC-20` – Quản trị viên gửi thông báo cảnh báo đào tạo hàng loạt qua Email
* **Môi trường kiểm thử:** `https://uniportal-sg.onrender.com/admin` (Tài khoản: `admin`)
* **Mô tả:** Chức năng gửi email thông báo hàng loạt hiện ở trạng thái **Blocked** do hệ thống chưa tích hợp dịch vụ SMTP gửi email thực tế trên môi trường triển khai Render.
