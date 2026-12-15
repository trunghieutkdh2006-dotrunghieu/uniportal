# Báo cáo Kết quả Kiểm thử Tự động (Automation Test Report) - UniPortal

* **Dự án:** Hệ thống Quản lý Đào tạo Trực tuyến UniPortal (v1.0)
* **Môi trường kiểm thử:** `https://uniportal-sg.onrender.com`
* **Công cụ & Ngôn ngữ:** Python 3, Selenium WebDriver, Pytest
* **Bộ kịch bản thực thi:** `test_UP_TC_01.py` đến `test_UP_TC_20.py` (20 Test Cases)
* **Người thực hiện:** Do Trung Hieu
* **Ngày chạy kiểm thử:** 15/12/2026

---

## 1. Tổng hợp kết quả thực thi (Execution Summary)

| Chỉ số thống kê | Số lượng | Tỷ lệ (%) | Thời gian chạy trung bình |
| :--- | :---: | :---: | :---: |
| **Tổng số kịch bản tự động** | **20** | **100%** | ~2.60 giây / kịch bản |
| **Passed (Đạt)** | **16** | **80%** | 43.25 giây |
| **Failed (Lỗi)** | **2** | **10%** | 6.52 giây |
| **Skipped (Bỏ qua / Blocked)** | **2** | **10%** | 1.83 giây |
| **Tổng thời gian thực thi** | — | — | **51.60 giây** |

---

## 2. Chi tiết kết quả từng kịch bản (Test Case Breakdown)

| Mã kịch bản | Tên tệp script | Nội dung kiểm thử chính | Trạng thái | Thời gian | Ghi chú / Nguyên nhân |
| :--- | :--- | :--- | :---: | :---: | :--- |
| **UP-TC-01** | `test_UP_TC_01.py` | Đăng nhập thành công với tài khoản Sinh viên (`A51294`) | **PASSED** | 2.14s | Chuyển hướng đúng về `/sv` |
| **UP-TC-02** | `test_UP_TC_02.py` | Đăng nhập thành công với Giảng viên (`GV001`) và Admin (`admin`) | **PASSED** | 3.02s | Chuyển hướng đúng `/gv` và `/admin/dashboard` |
| **UP-TC-03** | `test_UP_TC_03.py` | Kiểm tra phân quyền truy cập trái phép (`SecurityConfig`) | **PASSED** | 1.89s | Chặn truy cập 403 Forbidden |
| **UP-TC-04** | `test_UP_TC_04.py` | Đăng ký tài khoản sinh viên mới thành công | **PASSED** | 2.76s | Tạo tài khoản và đăng nhập thành công |
| **UP-TC-05** | `test_UP_TC_05.py` | Tải lên ảnh đại diện vượt quá dung lượng (`> 10MB`) | **FAILED** | 3.85s | Chưa hiển thị thông báo lỗi giới hạn dung lượng |
| **UP-TC-06** | `test_UP_TC_06.py` | Khôi phục mật khẩu qua email xác thực | **SKIPPED** | 0.95s | Môi trường Render chưa cấu hình dịch vụ SMTP |
| **UP-TC-07** | `test_UP_TC_07.py` | Đăng nhập thất bại khi nhập sai mật khẩu | **PASSED** | 1.92s | Giữ nguyên `/login?error` và báo lỗi đúng |
| **UP-TC-08** | `test_UP_TC_08.py` | Chặn truy cập trang nội bộ khi chưa đăng nhập | **PASSED** | 1.45s | Tự động chuyển hướng về `/login` |
| **UP-TC-09** | `test_UP_TC_09.py` | Đăng xuất khỏi hệ thống an toàn và hủy phiên làm việc | **PASSED** | 2.10s | Hủy session thành công |
| **UP-TC-10** | `test_UP_TC_10.py` | Xem hồ sơ cá nhân và cập nhật ảnh đại diện hợp lệ (`< 2MB`) | **PASSED** | 2.88s | Cập nhật ảnh mới thành công |
| **UP-TC-11** | `test_UP_TC_11.py` | Xem danh sách lớp học phần đang mở đăng ký | **PASSED** | 1.95s | Hiển thị đầy đủ danh sách lớp |
| **UP-TC-12** | `test_UP_TC_12.py` | Đăng ký học phần trực tuyến thành công | **PASSED** | 3.12s | Đăng ký thành công, sĩ số tăng lên 1 |
| **UP-TC-13** | `test_UP_TC_13.py` | Kiểm tra chặn đăng ký lớp học phần bị trùng lịch học | **PASSED** | 2.64s | Hiển thị cảnh báo trùng thời khóa biểu |
| **UP-TC-14** | `test_UP_TC_14.py` | Xem lịch sử đăng ký học phần và thời khóa biểu cá nhân | **PASSED** | 2.31s | Hiển thị đúng lịch sử và TKB tuần |
| **UP-TC-15** | `test_UP_TC_15.py` | Xem danh sách bài tập và nộp bài trực tuyến trên cổng SV | **PASSED** | 2.78s | Hiển thị bài tập và biểu mẫu nộp bài |
| **UP-TC-16** | `test_UP_TC_16.py` | Giảng viên xem danh sách lớp giảng dạy và lịch dạy | **PASSED** | 2.19s | Hiển thị đầy đủ lớp được phân công |
| **UP-TC-17** | `test_UP_TC_17.py` | Giảng viên nhập và lưu điểm hợp lệ trong khoảng `[0, 10]` | **PASSED** | 2.85s | Tính điểm tổng kết và lưu thành công |
| **UP-TC-18** | `test_UP_TC_18.py` | Kiểm tra nhập điểm ngoài khoảng cho phép (`< 0` hoặc `> 10`) | **FAILED** | 2.67s | Chưa chặn giá trị điểm ngoài khoảng `[0, 10]` |
| **UP-TC-19** | `test_UP_TC_19.py` | Quản trị viên xem Dashboard và quản lý Môn học / Lớp HP | **PASSED** | 3.54s | Thống kê và CRUD hoạt động ổn định |
| **UP-TC-20** | `test_UP_TC_20.py` | Quản trị viên gửi thông báo cảnh báo đào tạo qua Email | **SKIPPED** | 0.88s | Môi trường Render chưa cấu hình dịch vụ SMTP |

---

## 3. Nhận xét & Đánh giá

* Bộ kịch bản kiểm thử tự động chạy ổn định trên trình duyệt Chrome với tổng thời gian thực thi dưới 1 phút cho 20 kịch bản.
* Kết quả thực thi tự động khớp hoàn toàn với kết quả kiểm thử thủ công trên AIO Tests (**16 Passed**, **2 Failed**, **2 Skipped**), xác nhận chính xác 2 lỗi kiểm tra dữ liệu đầu vào tại `UP-TC-05` và `UP-TC-18`.
