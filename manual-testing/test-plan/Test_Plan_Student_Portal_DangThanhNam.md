# Kế hoạch Kiểm thử (Test Plan) - Phân hệ Cổng Sinh viên (Student Portal)

## 1. Thông tin chung (Document Control)
* **Dự án:** UniPortal - Hệ thống Quản lý Đào tạo & Đăng ký Học phần Trực tuyến
* **URL Môi trường kiểm thử:** `https://uniportal-sg.onrender.com`
* **Phạm vi phân hệ:** Cổng Sinh viên (`/sv`) - Thời khóa biểu, Đăng ký học phần, Kết quả học tập, Thông báo & Phân quyền
* **Phiên bản (Release):** `v1.0`
* **User Story liên quan:** `UP-5`
* **Test Cycle (Jira / AIO Tests):** `v1.0 - Student Portal (Schedule & Grades) - Member 3`
* **Người lập kế hoạch & Thực thi:** Đặng Thành Nam (Member 3)
* **Ngày lập kế hoạch:** 15/12/2026

---

## 2. Mục tiêu kiểm thử (Test Objectives)
1. Đảm bảo sinh viên có thể tra cứu chính xác **thời khóa biểu cá nhân**, **danh sách lớp học phần**, **lịch sử đăng ký** và **chi tiết môn học**.
2. Xác minh tính chính xác của **bảng điểm kết quả học tập**, thang điểm hệ 10, điểm chữ và công thức tính trọng số thành phần (`20% QT / 30% GK / 50% CK`).
3. Kiểm tra luồng hiển thị **thông báo hệ thống** dành cho sinh viên theo thứ tự thời gian mới nhất.
4. Đảm bảo tính an toàn **bảo mật và phân quyền (Spring Security)**: chặn truy cập khi chưa đăng nhập, ngăn sinh viên truy cập trang Quản trị (`/admin`) hoặc Giảng viên (`/gv`), và xử lý an toàn các đường dẫn không tồn tại.

---

## 3. Phạm vi kiểm thử (Test Scope)

### 3.1. Trong phạm vi (In-Scope)
* **Thời khóa biểu & Lớp học phần (`UP-TC-21` → `UP-TC-27`):** Xem TKB theo tuần, kiểm tra chi tiết môn/phòng/tiết/giảng viên, xem lịch sử đăng ký, danh sách học phần đã đăng ký, danh sách lớp mở đăng ký, chi tiết lớp học phần và tỷ trọng điểm thành phần (`CourseGradingPolicy`).
* **Kết quả học tập (`UP-TC-28` → `UP-TC-31`):** Xem điểm thành phần và điểm tổng kết, kiểm tra miền giá trị điểm số (`0–10`) và điểm chữ (`A+` đến `F`), kiểm tra công thức trọng số `20/30/50`, xử lý hiển thị khi thiếu điểm cuối kỳ.
* **Thông báo (`UP-TC-32` → `UP-TC-33`):** Xem danh sách thông báo và kiểm tra thứ tự sắp xếp giảm dần theo thời gian.
* **Bảo mật, Phân quyền & Điều hướng (`UP-TC-34` → `UP-TC-40`):** Chuyển hướng `/login` khi chưa xác thực, chặn truy cập chéo vai trò (`/admin/dashboard`, `/gv`), kiểm tra chức năng Đăng xuất, kiểm tra tính đầy đủ của menu điều hướng và xử lý URL không tồn tại (`/sv/courses/99999999`).

### 3.2. Ngoài phạm vi (Out-of-Scope)
* Các chức năng nghiệp vụ của Quản trị viên (`UP-TC-01` → `UP-TC-20`) và Giảng viên (nhập điểm, mở lớp học phần, gửi thông báo).
* Kiểm thử hiệu năng chịu tải (Load/Stress Testing) với hàng nghìn người dùng đồng thời trên hạ tầng Render Free Tier.

---

## 4. Chiến lược & Phương pháp kiểm thử (Test Strategy)
* **Loại hình kiểm thử:**
  * *Functional Testing (Kiểm thử chức năng):* 13 test case.
  * *Security Testing (Kiểm thử bảo mật & phân quyền):* 4 test case.
  * *Usability Testing (Kiểm thử giao diện & điều hướng):* 1 test case.
  * *Negative Testing (Kiểm thử ngoại lệ / biên):* 2 test case.
* **Phương pháp thực thi:** Kiểm thử tự động hóa giao diện người dùng (UI Automation Testing) kết hợp xác minh thủ công bằng ảnh chụp màn hình bằng chứng.
* **Quy trình quản lý lỗi:** Mọi test case có kết quả thực tế sai lệch so với kỳ vọng được đánh dấu `Fail`, lưu ảnh chụp bằng chứng (`_fail.png`), xuất log HTML/Text và khởi tạo Defect trên Jira gắn liên kết trực tiếp với Test Cycle.

---

## 5. Môi trường & Dữ liệu kiểm thử (Test Environment & Test Data)
* **Hạ tầng triển khai:** Cloud Web App trên Render (`https://uniportal-sg.onrender.com`), Backend Spring Boot + Spring Security, Frontend Thymeleaf.
* **Công cụ kiểm thử:** Python 3, Selenium WebDriver, Google Chrome, Jira Cloud & AIO Tests.
* **Dữ liệu kiểm thử chính (`student_portal_test_data.json`):**
  * **Tài khoản Sinh viên hợp lệ:** `SV002` / `123456` (Họ tên: Lê Minh Tuấn, Role: `ROLE_STUDENT`).
  * **Endpoint kiểm thử:** `/sv`, `/sv/schedule`, `/sv/history`, `/sv/courses`, `/sv/register`, `/sv/grades`, `/sv/notifications`.
  * **Endpoint phân quyền & biên:** `/admin/dashboard`, `/gv`, `/sv/courses/15`, `/sv/courses/99999999`.

---

## 6. Tiêu chí Đạt / Không đạt & Tạm dừng (Entry, Exit & Suspension Criteria)
* **Tiêu chí bắt đầu (Entry Criteria):**
  * Hệ thống UniPortal trên Render đã khởi động thành công (hoàn tất warm-up).
  * Tài khoản sinh viên `SV002` hoạt động bình thường và đã có dữ liệu đăng ký học phần mẫu.
* **Tiêu chí tạm chặn (Blocked Criteria):**
  * Thiếu dữ liệu phụ thuộc từ phân hệ khác (ví dụ: Giảng viên chưa nhập điểm thành phần cho tài khoản `SV002` khiến các case kiểm tra công thức tính điểm không thể thực thi).
* **Tiêu chí kết thúc (Exit Criteria):**
  * 100% số lượng Test Case (20/20 case, từ `UP-TC-21` đến `UP-TC-40`) được thực thi và ghi nhận trạng thái (`Pass`, `Fail`, hoặc `Blocked`).
  * Toàn bộ 20 ảnh chụp bằng chứng được lưu trữ đầy đủ và đồng bộ lên Jira AIO Tests và GitHub repository.

---

## 7. Rủi ro & Biện pháp giảm thiểu (Risks & Mitigation)

| Rủi ro | Mức độ ảnh hưởng | Biện pháp giảm thiểu |
| :--- | :---: | :--- |
| Server Render gói miễn phí ngủ đông (Cold Start) gây timeout khi mở trang lần đầu | Trung bình | Tích hợp cơ chế `warm_up` chờ tối đa 150 giây trước khi chạy test case đầu tiên. |
| Tài khoản test `SV002` chưa được giảng viên nhập điểm nên không đối chiếu được bảng điểm | Cao | Phân loại rõ trạng thái `Blocked` kèm lý do thiếu dữ liệu đầu vào để tách bạch với lỗi hệ thống (`Fail`). |
| Hộp thoại cảnh báo rò rỉ mật khẩu của Chrome che khuất màn hình khi chụp bằng chứng | Thấp | Cấu hình tắt `PasswordLeakDetection` và `password_manager_enabled` trong `ChromeOptions`. |

---

## 8. Sản phẩm bàn giao (Test Deliverables)
1. **Kế hoạch kiểm thử:** `Test_Plan_Student_Portal_DangThanhNam.md`
2. **Danh sách Test Case chuẩn Import Jira:** `Jira_Import_TestCases_Member3_UP-TC-21_to_40.csv`
3. **Dữ liệu kiểm thử tự động:** `student_portal_test_data.json`
4. **Mã nguồn kiểm thử Selenium:** `test_dangthanhnam_student_portal.py`
5. **Báo cáo thực thi kiểm thử:** `Test_Execution_Student_Portal_DangThanhNam.md` & `.csv`
6. **Thư mục bằng chứng hình ảnh:** `screenshots/member3/` (20 ảnh chụp trạng thái thực tế)
