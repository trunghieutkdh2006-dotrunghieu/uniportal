# Kịch bản Kiểm thử Tổng quát (Test Scenarios) - Hệ thống UniPortal

* **Dự án:** Hệ thống Quản lý Đào tạo Trực tuyến UniPortal (v1.0)
* **Môi trường kiểm thử:** `https://uniportal-sg.onrender.com`
* **Người biên soạn:** Do Trung Hieu
* **Ngày lập:** 15/12/2026

---

## Danh sách Kịch bản Kiểm thử theo Phân hệ (Test Scenarios)

Tài liệu này mô tả các kịch bản kiểm thử cấp cao (High-level Test Scenarios) làm cơ sở để thiết kế chi tiết 20 trường hợp kiểm thử (`UN-TC-1` đến `UN-TC-20`).

| Mã TS | Phân hệ (Module) | Mô tả kịch bản kiểm thử (Test Scenario) | Các Test Case liên quan |
| :--- | :--- | :--- | :--- |
| **TS-01** | **Authentication & Security** | Xác minh luồng đăng nhập hợp lệ, đăng nhập thất bại và chuyển hướng đúng theo từng vai trò (Sinh viên, Giảng viên, Quản trị viên). | `UN-TC-1`, `UN-TC-2`, `UN-TC-7` |
| **TS-02** | **Authentication & Security** | Kiểm tra cơ chế bảo mật phiên làm việc: đăng xuất an toàn, chặn truy cập trang nội bộ khi chưa đăng nhập và chặn truy cập trái phép giữa các vai trò. | `UN-TC-3`, `UN-TC-8`, `UN-TC-9` |
| **TS-03** | **Authentication & Security** | Xác minh luồng tạo tài khoản sinh viên mới và khôi phục mật khẩu qua email xác thực. | `UN-TC-4`, `UN-TC-6` |
| **TS-04** | **Profile (Hồ sơ cá nhân)** | Kiểm tra xem thông tin cá nhân và tải lên ảnh đại diện (trường hợp tệp hợp lệ `< 2MB` và tệp vượt quá giới hạn dung lượng `> 10MB`). | `UN-TC-5`, `UN-TC-10` |
| **TS-05** | **Enrollment (Đăng ký học phần)** | Xác minh chức năng xem danh sách lớp mở đăng ký, đăng ký học phần thành công và cơ chế chặn đăng ký lớp bị trùng thời khóa biểu. | `UN-TC-11`, `UN-TC-12`, `UN-TC-13` |
| **TS-06** | **Schedule & Assignments (SV)** | Kiểm tra hiển thị lịch sử đăng ký, thời khóa biểu cá nhân theo tuần, xem danh sách bài tập và nộp bài trực tuyến trên cổng Sinh viên. | `UN-TC-14`, `UN-TC-15` |
| **TS-07** | **Lecturer Portal & Grading** | Xác minh chức năng xem danh sách lớp giảng dạy, lịch dạy và nhập điểm sinh viên (bao gồm kiểm tra dữ liệu hợp lệ và ngoài khoảng `[0, 10]`). | `UN-TC-16`, `UN-TC-17`, `UN-TC-18` |
| **TS-08** | **Admin Portal & Notifications** | Kiểm tra trang thống kê Dashboard, quản lý danh mục Môn học / Lớp học phần (CRUD) và gửi thông báo cảnh báo đào tạo hàng loạt qua Email. | `UN-TC-19`, `UN-TC-20` |
