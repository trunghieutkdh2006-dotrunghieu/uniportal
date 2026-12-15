# Kịch bản Kiểm thử (Test Scenarios) - Phân hệ Cổng Sinh viên (Student Portal)

## 1. Thông tin chung
* **Hệ thống kiểm thử:** UniPortal - Cổng Đăng Ký Học Phần Trực Tuyến (`https://uniportal-sg.onrender.com`)
* **Phân hệ:** Cổng Sinh viên (`/sv`)
* **User Story liên quan:** `UP-5`
* **Phiên bản (Release):** `v1.0`
* **Người thiết kế:** Đặng Thành Nam (Member 3)
* **Ngày lập:** 15/12/2026

---

## 2. Danh sách Kịch bản Kiểm thử (Test Scenarios)

### Nhóm 1: Thời khóa biểu & Đăng ký học phần (`/sv/schedule`, `/sv/courses`, `/sv/register`, `/sv/history`)

| Mã Kịch bản | Tên Kịch bản Kiểm thử (Test Scenario) | Mục tiêu kiểm tra | Các Test Case chi tiết liên quan |
| :--- | :--- | :--- | :--- |
| **`TS-SV-01`** | **Kiểm tra hiển thị và thông tin chi tiết trên Thời khóa biểu cá nhân** | Xác minh thời khóa biểu hiển thị đúng cấu trúc các thứ trong tuần và đầy đủ thông tin từng buổi học (tên môn/mã lớp, phòng học, tiết học, giảng viên). | `UP-TC-21` (`UN-TC-111`)<br>`UP-TC-22` (`UN-TC-112`) |
| **`TS-SV-02`** | **Kiểm tra tra cứu danh sách học phần đã đăng ký và lịch sử đăng ký** | Xác minh sinh viên xem được chính xác danh sách các lớp học phần đã đăng ký và lịch sử thao tác đăng ký/hủy học phần mà không phát sinh lỗi. | `UP-TC-23` (`UN-TC-113`)<br>`UP-TC-24` (`UN-TC-114`) |
| **`TS-SV-03`** | **Kiểm tra danh sách lớp học phần đang mở đăng ký** | Xác minh hệ thống hiển thị đầy đủ các thông tin cần thiết để sinh viên lựa chọn đăng ký lớp (mã lớp, tên môn, số tín chỉ, lịch học, phòng học, sĩ số). | `UP-TC-25` (`UN-TC-115`) |
| **`TS-SV-04`** | **Kiểm tra trang chi tiết lớp học phần và chính sách điểm thành phần** | Xác minh khi mở chi tiết một lớp học phần, hệ thống hiển thị đầy đủ giảng viên phụ trách, lịch học và tỷ trọng điểm thành phần (`CourseGradingPolicy`). | `UP-TC-26` (`UN-TC-116`)<br>`UP-TC-27` (`UN-TC-117`) |

---

### Nhóm 2: Kết quả học tập & Bảng điểm (`/sv/grades`)

| Mã Kịch bản | Tên Kịch bản Kiểm thử (Test Scenario) | Mục tiêu kiểm tra | Các Test Case chi tiết liên quan |
| :--- | :--- | :--- | :--- |
| **`TS-SV-05`** | **Kiểm tra hiển thị bảng điểm và miền giá trị hợp lệ của điểm số** | Xác minh bảng điểm hiển thị đầy đủ điểm thành phần, điểm tổng kết hệ 10 nằm trong khoảng `[0–10]` và điểm chữ thuộc tập `{A+, A, B+, B, C+, C, D+, D, F}`. | `UP-TC-28` (`UN-TC-118`)<br>`UP-TC-29` (`UN-TC-119`) |
| **`TS-SV-06`** | **Kiểm tra độ chính xác của công thức tính điểm tổng kết và xử lý thiếu điểm cuối kỳ** | Xác minh điểm tổng kết khớp công thức trọng số `20% QT + 30% GK + 50% CK` khi đủ điểm, và hiển thị trạng thái chờ (`Chưa có điểm` / `-`, không quy về `F`) khi chưa có điểm CK. | `UP-TC-30` (`UN-TC-120`)<br>`UP-TC-31` (`UN-TC-121`) |

---

### Nhóm 3: Thông báo hệ thống (`/sv/notifications`)

| Mã Kịch bản | Tên Kịch bản Kiểm thử (Test Scenario) | Mục tiêu kiểm tra | Các Test Case chi tiết liên quan |
| :--- | :--- | :--- | :--- |
| **`TS-SV-07`** | **Kiểm tra hiển thị và thứ tự sắp xếp thông báo dành cho sinh viên** | Xác minh danh sách thông báo tải bình thường, không lỗi hệ thống và luôn sắp xếp theo thời gian giảm dần (thông báo mới nhất nằm trên cùng). | `UP-TC-32` (`UN-TC-122`)<br>`UP-TC-33` (`UN-TC-123`) |

---

### Nhóm 4: Bảo mật, Phân quyền, Điều hướng & Xử lý ngoại lệ

| Mã Kịch bản | Tên Kịch bản Kiểm thử (Test Scenario) | Mục tiêu kiểm tra | Các Test Case chi tiết liên quan |
| :--- | :--- | :--- | :--- |
| **`TS-SV-08`** | **Kiểm tra cơ chế xác thực (Authentication) và hủy phiên đăng nhập** | Xác minh người dùng chưa đăng nhập hoặc đã đăng xuất không thể truy cập trực tiếp các trang `/sv`, `/sv/schedule`, `/sv/grades` và bị chuyển hướng về `/login`. | `UP-TC-34` (`UN-TC-124`)<br>`UP-TC-35` (`UN-TC-125`)<br>`UP-TC-37` (`UN-TC-127`) |
| **`TS-SV-09`** | **Kiểm tra phân quyền truy cập chéo vai trò (Authorization)** | Xác minh tài khoản sinh viên (`ROLE_STUDENT`) bị chặn truy cập trái phép vào trang Quản trị (`/admin/dashboard`) và trang Giảng viên (`/gv`). | `UP-TC-36` (`UN-TC-126`) |
| **`TS-SV-10`** | **Kiểm tra tính đầy đủ và khả năng tải trang của thanh điều hướng (Menu)** | Xác minh menu sinh viên có đủ các chức năng chính và tất cả các đường dẫn đều mở được bình thường, không lỗi 404/500. | `UP-TC-38` (`UN-TC-128`)<br>`UP-TC-39` (`UN-TC-129`) |
| **`TS-SV-11`** | **Kiểm tra xử lý ngoại lệ khi truy cập lớp học phần không tồn tại (Negative)** | Xác minh hệ thống xử lý an toàn, chuyển hướng hợp lý và không lộ stack trace / lỗi 500 khi nhập ID lớp học phần không tồn tại (`/sv/courses/99999999`). | `UP-TC-40` (`UN-TC-130`) |

---

## 3. Ma trận truy xuất nguồn gốc (Traceability Matrix: Scenario ↔ Test Case)

| Tổng số Kịch bản (Test Scenarios) | Tổng số Test Case ánh xạ | Độ bao phủ chức năng |
| :---: | :---: | :---: |
| **11 Scenarios (`TS-SV-01` → `TS-SV-11`)** | **20 Test Cases (`UP-TC-21` → `UP-TC-40`)** | **100% các Test Case đều được bao phủ bởi Scenario** |
