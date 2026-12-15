# Dữ liệu Kiểm thử (Test Data) - Hệ thống UniPortal

Tài liệu này tổng hợp toàn bộ bộ dữ liệu đầu vào (tài khoản, thông tin đăng ký, dữ liệu điểm số và tệp tin) được sử dụng cho quá trình kiểm thử thủ công (`UP-TC-01` đến `UP-TC-20`).

---

## 1. Tài khoản kiểm thử theo vai trò (Roles)

| Vai trò (Role) | Tên đăng nhập (Username) | Mật khẩu (Password) | Mục đích sử dụng |
| :--- | :--- | :--- | :--- |
| **Sinh viên (Student)** | `A51294` | `123456` | Đăng nhập cổng SV, xem TKB, đăng ký học phần, nộp bài tập, đổi avatar (`UP-TC-01`, `03`, `05`, `07`, `09`–`15`) |
| **Giảng viên (Lecturer)** | `GV001` | `123456` | Đăng nhập cổng GV, xem lớp giảng dạy, nhập điểm sinh viên (`UP-TC-02`, `16`–`18`) |
| **Quản trị viên (Admin)** | `admin` | `123456` | Quản trị hệ thống, xem Dashboard, CRUD môn học/lớp học phần, gửi thông báo (`UP-TC-02`, `19`, `20`) |

---

## 2. Dữ liệu đăng ký tài khoản & Khôi phục mật khẩu

* **Đăng ký mới (`UP-TC-04`):**
  * Họ và tên: `Nguyễn Văn A`
  * Mã sinh viên: `SV2026999`
  * Mật khẩu: `123456`
* **Khôi phục mật khẩu (`UP-TC-06`):**
  * Email sinh viên: `a51294@uniportal.edu.vn`
* **Đăng nhập thất bại (`UP-TC-07`):**
  * Tên đăng nhập: `A51294` | Mật khẩu sai: `sai_mat_khau_123`

---

## 3. Dữ liệu kiểm thử nhập điểm (`UP-TC-17`, `UP-TC-18`)

| Loại kiểm thử | Điểm chuyên cần (CC) | Điểm giữa kỳ (GK) | Điểm cuối kỳ (CK) | Kết quả mong đợi |
| :--- | :---: | :---: | :---: | :--- |
| **Hợp lệ (Valid)** | `9.0` | `8.5` | `8.0` | Tính đúng điểm tổng kết và lưu thành công |
| **Vượt cận trên (> 10)** | `12.5` | — | — | Hệ thống chặn lưu và báo lỗi ngoài khoảng `[0, 10]` |
| **Dưới cận dưới (< 0)** | `-2` | — | — | Hệ thống chặn lưu và báo lỗi ngoài khoảng `[0, 10]` |

---

## 4. Tệp tin kiểm thử tải lên (`UP-TC-05`, `UP-TC-10`)

* **`avatar_valid.png`**: Ảnh định dạng PNG, dung lượng `500KB` (< 2MB) — dùng để kiểm thử cập nhật ảnh đại diện thành công.
* **`large_avatar.png`**: Ảnh định dạng PNG, dung lượng `15MB` (> 10MB) — dùng để kiểm thử cơ chế chặn tệp vượt quá dung lượng cho phép (`GlobalUploadExceptionHandler`).
