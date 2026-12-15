# Báo cáo Tổng kết Kiểm thử (Test Summary Report) - Phân hệ Cổng Sinh viên (Student Portal)

## 1. Thông tin chung (Report Overview)
* **Dự án:** UniPortal - Hệ thống Quản lý Đào tạo & Đăng ký Học phần Trực tuyến
* **URL Môi trường kiểm thử:** `https://uniportal-sg.onrender.com`
* **Phạm vi phân hệ:** Cổng Sinh viên (`/sv`) - Thời khóa biểu, Đăng ký học phần, Kết quả học tập, Thông báo & Bảo mật
* **Phiên bản (Release):** `v1.0`
* **Test Cycle (Jira / AIO Tests):** `v1.0 - Student Portal (Schedule & Grades) - Member 3`
* **User Story liên quan:** `UP-5`
* **Người thực hiện & Lập báo cáo:** Đặng Thành Nam (Member 3)
* **Ngày báo cáo:** 15/12/2026

---

## 2. Tóm tắt kết quả thực thi (Execution Summary)
Toàn bộ **20/20 test case** (`UP-TC-21` đến `UP-TC-40`, ánh xạ mã Jira `UN-TC-111` đến `UN-TC-130`) đã được thực thi tự động bằng Python Selenium WebDriver kết hợp xác minh giao diện thực tế.

| Chỉ số (Metric) | Số lượng | Tỷ lệ (%) | Ghi chú |
| :--- | :---: | :---: | :--- |
| **Tổng số Test Case (Total)** | **20** | **100%** | Thực thi đầy đủ 100% kế hoạch |
| **Đạt (Passed)** | **15** | **75%** | Các luồng chính & bảo mật hoạt động ổn định |
| **Không đạt (Failed)** | **1** | **5%** | Phát hiện 1 lỗi thiếu hiển thị tỷ trọng điểm (`UP-TC-27`) |
| **Bị chặn (Blocked)** | **4** | **20%** | Do tài khoản test `SV002` chưa có dữ liệu điểm từ GV |

### Phân bổ kết quả theo nhóm chức năng (Test Coverage by Module)

| Nhóm chức năng (Component) | Tổng số | Pass | Fail | Blocked | Tỷ lệ Pass (trên số case chạy được) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Thời khóa biểu & Lớp học phần** (`UP-TC-21` → `27`) | 7 | 6 | 1 | 0 | 85.7% (6/7) |
| **Kết quả học tập & Bảng điểm** (`UP-TC-28` → `31`) | 4 | 0 | 0 | 4 | N/A (Chờ dữ liệu điểm) |
| **Thông báo hệ thống** (`UP-TC-32` → `33`) | 2 | 2 | 0 | 0 | 100% (2/2) |
| **Bảo mật, Phân quyền & Điều hướng** (`UP-TC-34` → `40`) | 7 | 7 | 0 | 0 | 100% (7/7) |

---

## 3. Phân tích Lỗi (Defect Analysis) & Các vấn đề tồn đọng

### 3.1. Danh sách Defect phát hiện (`Failed` - 1 lỗi)
| Mã Lỗi (Bug ID) | Test Case | Mức độ (Severity) | Tóm tắt lỗi (Summary) | Trạng thái |
| :--- | :---: | :---: | :--- | :---: |
| **`BUG-UP-TC-27`** | `UP-TC-27` (`UN-TC-117`) | Minor / Low | Trang chi tiết lớp học phần (`/sv/courses/15`) hiển thị đủ giảng viên và lịch học nhưng **thiếu thông tin tỷ trọng điểm thành phần (`CourseGradingPolicy`)**. | Open |

* **Nguyên nhân gốc rễ (Root Cause):** Controller hoặc Template HTML của trang chi tiết lớp học phần (`/sv/courses/{id}`) chưa truy vấn và hiển thị tỷ trọng điểm (Quá trình / Giữa kỳ / Cuối kỳ) từ bảng `CourseGradingPolicy`.
* **Ảnh hưởng:** Sinh viên không nắm được cơ cấu tính điểm của môn học ngay tại trang chi tiết lớp học phần.
* **Bằng chứng:** `screenshots/member3/UP-TC-27_fail.png`

### 3.2. Phân tích nguyên nhân bị chặn (`Blocked` - 4 case)
* **Các Test Case ảnh hưởng:** `UP-TC-28`, `UP-TC-29`, `UP-TC-30`, `UP-TC-31` (`UN-TC-118` → `UN-TC-121`).
* **Nguyên nhân:** Tài khoản kiểm thử `SV002` (Lê Minh Tuấn) đã đăng ký 16 học phần nhưng **chưa được giảng viên nhập điểm thành phần** trên hệ thống, dẫn đến trang `/sv/grades` chưa có bản ghi điểm nào để kiểm tra miền giá trị (`0–10`), điểm chữ (`A+..F`), công thức trọng số `20/30/50` và trạng thái thiếu điểm cuối kỳ.
* **Hướng khắc phục:** Sử dụng tài khoản Giảng viên (`GV001`) nhập dữ liệu điểm mẫu cho sinh viên `SV002` và chạy lại nhóm 4 test case này (`python3 test_dangthanhnam_student_portal.py --only 8 9 10 11`).

---

## 4. Đánh giá chất lượng & Khuyến nghị (Conclusion & Recommendations)

### 4.1. Đánh giá chung
* **Điểm mạnh:** Hệ thống bảo mật Spring Security hoạt động chính xác 100% (tự động chuyển hướng về `/login` khi chưa đăng nhập, chặn truy cập trái phép sang trang `/admin/dashboard` và `/gv`, hủy phiên làm việc an toàn khi đăng xuất và xử lý tốt URL không tồn tại mà không lộ lỗi 500). Các chức năng xem thời khóa biểu, lịch sử đăng ký, danh sách lớp mở đăng ký và thông báo hoạt động ổn định.
* **Điểm cần cải thiện:** Cần bổ sung hiển thị tỷ trọng điểm thành phần ở trang chi tiết học phần và bổ sung dữ liệu điểm mẫu cho tài khoản `SV002` để hoàn tất nghiệm thu 4 case liên quan đến bảng điểm.

### 4.2. Khuyến nghị phát hành (Release Sign-off)
* **Kết luận:** **Đạt điều kiện nghiệm thu có điều kiện (Conditional Pass)** cho phân hệ Cổng Sinh viên phiên bản `v1.0`. Lỗi `BUG-UP-TC-27` thuộc mức độ Minor (hiển thị giao diện), không ảnh hưởng đến luồng nghiệp vụ cốt lõi và bảo mật của sinh viên, có thể khắc phục trong bản cập nhật `v1.0.1`.

---

## 5. Tài liệu & Bằng chứng đính kèm (Artifacts)
* **Test Plan:** `Test_Plan_Student_Portal_DangThanhNam.md`
* **Test Cases (Jira Import):** `Jira_Import_TestCases_Member3_UP-TC-21_to_40.csv`
* **Test Execution Log:** `Test_Execution_Student_Portal_DangThanhNam.md` & `.csv`
* **Test Data:** `student_portal_test_data.json`
* **Automation Script:** `test_dangthanhnam_student_portal.py`
* **Screenshots:** `screenshots/member3/` (20 ảnh chụp bằng chứng thực tế)
