# Nhật ký Thực thi Kiểm thử (Test Execution) - Hệ thống UniPortal

* **Đợt chạy kiểm thử (Test Cycle):** Run 1 - Kiểm thử chức năng toàn hệ thống (v1.0)
* **Công cụ quản lý:** AIO Tests
* **Môi trường kiểm thử:** `https://uniportal-sg.onrender.com`
* **Người thực hiện:** Do Trung Hieu
* **Ngày thực thi:** 15/12/2026

---

## Tóm tắt kết quả thực thi

* **Tổng số Test Case:** 20
* **Passed:** 16 (80%)
* **Failed:** 2 (10%)
* **Blocked:** 2 (10%)

---

## Bảng kết quả thực thi chi tiết (20 Test Cases)

| Mã TC | Tên kịch bản kiểm thử | Phân hệ | Kết quả | Mã lỗi (nếu có) | Ghi chú thực tế |
| :--- | :--- | :--- | :---: | :---: | :--- |
| **UN-TC-1** | Đăng nhập thành công với tài khoản Sinh viên hợp lệ | Authentication | **Passed** | — | Chuyển hướng đúng về `/sv` |
| **UN-TC-2** | Đăng nhập thành công với tài khoản Giảng viên và Admin | Authentication | **Passed** | — | Chuyển hướng đúng `/gv` và `/admin/dashboard` |
| **UN-TC-3** | Kiểm tra phân quyền truy cập trái phép giữa các vai trò (SecurityConfig) | Authentication | **Passed** | — | Chặn truy cập trái phép (403 Forbidden) |
| **UN-TC-4** | Đăng ký tài khoản sinh viên mới thành công | Authentication | **Passed** | — | Tạo tài khoản thành công và đăng nhập được |
| **UN-TC-5** | Tải lên ảnh đại diện vượt quá dung lượng cho phép (GlobalUploadExceptionHandler) | Profile | **Failed** | `BUG-01` | Hệ thống chưa xử lý hoặc báo lỗi không đúng như kỳ vọng khi tải tệp > 10MB |
| **UN-TC-6** | Khôi phục mật khẩu qua email xác thực | Authentication | **Blocked** | `BUG-03` | Chưa cấu hình dịch vụ gửi email thực tế (SMTP) trên môi trường Render |
| **UN-TC-7** | Đăng nhập thất bại khi nhập sai mật khẩu | Authentication | **Passed** | — | Giữ nguyên `/login?error` và báo lỗi đúng |
| **UN-TC-8** | Kiểm tra chặn truy cập trang nội bộ khi chưa đăng nhập | Authentication | **Passed** | — | Tự động chuyển hướng về `/login` |
| **UN-TC-9** | Đăng xuất khỏi hệ thống an toàn và hủy phiên làm việc | Authentication | **Passed** | — | Hủy session thành công |
| **UN-TC-10** | Xem thông tin hồ sơ cá nhân và cập nhật ảnh đại diện hợp lệ (<2MB) | Profile | **Passed** | — | Cập nhật ảnh mới hiển thị chính xác |
| **UN-TC-11** | Xem danh sách lớp học phần đang mở đăng ký | Enrollment | **Passed** | — | Hiển thị đầy đủ thông tin lớp học phần |
| **UN-TC-12** | Đăng ký học phần trực tuyến thành công | Enrollment | **Passed** | — | Đăng ký thành công, sĩ số tăng lên 1 |
| **UN-TC-13** | Kiểm tra chặn đăng ký lớp học phần bị trùng lịch học | Enrollment | **Passed** | — | Chặn đăng ký và cảnh báo trùng TKB |
| **UN-TC-14** | Xem lịch sử đăng ký học phần và thời khóa biểu cá nhân | Schedule | **Passed** | — | Hiển thị đúng lịch sử và TKB tuần |
| **UN-TC-15** | Xem danh sách bài tập và nộp bài trực tuyến trên cổng Sinh viên | Assignments | **Passed** | — | Hiển thị bài tập và biểu mẫu nộp bài |
| **UN-TC-16** | Giảng viên xem danh sách lớp giảng dạy và lịch dạy trong kỳ | Lecturer Portal | **Passed** | — | Hiển thị đúng lớp được phân công |
| **UN-TC-17** | Giảng viên nhập và lưu điểm hợp lệ trong khoảng `[0, 10]` | Grading | **Passed** | — | Tính điểm tổng kết và lưu thành công |
| **UN-TC-18** | Kiểm tra nhập điểm ngoài khoảng cho phép (`< 0` hoặc `> 10`) | Grading | **Failed** | `BUG-02` | Không chặn nhập điểm ngoài khoảng `[0, 10]` |
| **UN-TC-19** | Quản trị viên xem Dashboard và quản lý Môn học / Lớp học phần (CRUD) | Admin CRUD | **Passed** | — | Thống kê và CRUD hoạt động ổn định |
| **UN-TC-20** | Quản trị viên gửi thông báo cảnh báo đào tạo hàng loạt qua Email | Notifications | **Blocked** | `BUG-04` | Chưa cấu hình dịch vụ gửi email thực tế trên server |
