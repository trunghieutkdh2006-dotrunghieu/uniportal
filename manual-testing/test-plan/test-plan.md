# Kế hoạch Kiểm thử (Test Plan) - Hệ thống UniPortal

* **Dự án:** Hệ thống Quản lý Đào tạo Trực tuyến UniPortal (v1.0)
* **Môi trường kiểm thử:** `https://uniportal-sg.onrender.com`
* **Người lập kế hoạch:** Do Trung Hieu
* **Ngày lập:** 15/12/2026

---

## 1. Mục tiêu kiểm thử (Objectives)
* Đảm bảo các chức năng cốt lõi của hệ thống UniPortal hoạt động đúng theo đặc tả yêu cầu trên cả 3 vai trò người dùng (**Sinh viên**, **Giảng viên**, **Quản trị viên**).
* Xác minh tính bảo mật và phân quyền truy cập giữa các cổng chức năng (`Spring Security`).
* Phát hiện sớm các lỗi giao diện, lỗi xử lý dữ liệu biên và lỗi ràng buộc nghiệp vụ trước khi bàn giao.

---

## 2. Phạm vi kiểm thử (Scope)

### Trong phạm vi (In-Scope)
* **Xác thực & Phân quyền (Authentication & Security):** Đăng nhập, đăng ký, đăng xuất, khôi phục mật khẩu, kiểm soát truy cập trái phép theo vai trò.
* **Hồ sơ cá nhân (Profile):** Xem thông tin cá nhân, cập nhật ảnh đại diện (kiểm tra định dạng và giới hạn dung lượng).
* **Cổng Sinh viên (Student Portal):** Xem danh sách lớp học phần mở đăng ký, đăng ký học phần, kiểm tra trùng lịch học, xem lịch sử đăng ký, thời khóa biểu, xem và nộp bài tập trực tuyến.
* **Cổng Giảng viên (Lecturer Portal):** Xem danh sách lớp giảng dạy, lịch dạy, nhập điểm quá trình/thi kết thúc học phần và kiểm tra dữ liệu biên `[0, 10]`.
* **Cổng Quản trị (Admin Portal):** Xem thống kê Dashboard, quản lý danh mục Môn học / Lớp học phần (CRUD), gửi thông báo đào tạo.

### Ngoài phạm vi (Out-of-Scope)
* Kiểm thử chịu tải (Load Testing / Stress Testing) với hàng nghìn người dùng đồng thời.
* Kiểm thử tích hợp dịch vụ gửi Email thực tế (SMTP) trên môi trường triển khai miễn phí.

---

## 3. Môi trường & Công cụ kiểm thử (Environment & Tools)
* **Hệ thống triển khai (AUT):** Web App chạy trên nền tảng Render (`https://uniportal-sg.onrender.com`), xây dựng bằng Java Spring Boot.
* **Trình duyệt kiểm thử:** Google Chrome (phiên bản mới nhất trên macOS).
* **Công cụ quản lý kiểm thử:** AIO Tests (Jira Cloud) để quản lý Test Case, thực thi Test Run và theo dõi kết quả.
* **Công cụ lưu trữ & báo cáo:** GitHub Repository (`uniportal/manual-testing`).

---

## 4. Tiêu chí Bắt đầu & Kết thúc (Entry & Exit Criteria)

### Tiêu chí bắt đầu (Entry Criteria)
* Hệ thống đã được triển khai ổn định trên môi trường kiểm thử (`Render`).
* Bộ dữ liệu mẫu (`seed-data.json`) và tài khoản cho 3 vai trò (`A51294`, `GV001`, `admin`) đã sẵn sàng.
* Hoàn tất biên soạn danh sách 20 Test Case (`UN-TC-1` đến `UN-TC-20`).

### Tiêu chí kết thúc (Exit Criteria)
* Thực thi 100% các Test Case đã thiết kế (`20/20` trường hợp).
* Toàn bộ các lỗi phát hiện (`Failed`) và trường hợp bị chặn (`Blocked`) đều được ghi nhận đầy đủ vào `bug-reports.md` kèm bằng chứng cụ thể.
* Hoàn tất báo cáo tổng kết kiểm thử (`test-reports.md`).
