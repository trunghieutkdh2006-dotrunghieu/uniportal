# Báo cáo Thực thi Kiểm thử (Test Execution Report) - Phân hệ Sinh viên

## 1. Thông tin chung
* **Hệ thống kiểm thử:** UniPortal - Cổng Đăng Ký Học Phần Trực Tuyến (`https://uniportal-sg.onrender.com`)
* **Phiên bản (Release):** `v1.0`
* **Test Cycle (Jira / AIO Tests):** `v1.0 - Student Portal (Schedule & Grades) - Member 3`
* **User Story liên quan:** `UP-5`
* **Người thực hiện:** Đặng Thành Nam (Member 3)
* **Ngày thực thi:** 15/12/2026
* **Tài khoản kiểm thử:** `SV002` (Lê Minh Tuấn - `ROLE_STUDENT`)

---

## 2. Tổng hợp kết quả (Execution Summary)

| Trạng thái (Status) | Số lượng | Tỷ lệ (%) | Danh sách mã Test Case |
| :--- | :---: | :---: | :--- |
| **Pass** | 15 | 75% | `UP-TC-21` → `UP-TC-26`, `UP-TC-32` → `UP-TC-40` (`UN-TC-111` → `116`, `UN-TC-122` → `130`) |
| **Fail** | 1 | 5% | `UP-TC-27` (`UN-TC-117`) |
| **Blocked** | 4 | 20% | `UP-TC-28` → `UP-TC-31` (`UN-TC-118` → `121`) |
| **Tổng cộng** | **20** | **100%** | **`UP-TC-21` → `UP-TC-40` (`UN-TC-111` → `UN-TC-130`)** |

---

## 3. Chi tiết kết quả thực thi từng Test Case

| Test Key | Jira Key | Tên Test Case | Mức ưu tiên | Trạng thái | Kết quả thực tế (Actual Results) | Mã lỗi / Ghi chú | Bằng chứng (Screenshot) |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- |
| `UP-TC-21` | `UN-TC-111` | Xem thời khóa biểu cá nhân theo tuần/học kỳ | Medium | **Pass** | Thời khóa biểu hiển thị đầy đủ các mốc từ Thứ 2 đến Chủ nhật. | - | `screenshots/member3/UP-TC-21_pass.png` |
| `UP-TC-22` | `UN-TC-112` | Thời khóa biểu hiển thị đủ môn, phòng học, tiết học và giảng viên | Medium | **Pass** | Mỗi buổi học hiển thị đủ tên môn học, phòng học, tiết học và giảng viên. | - | `screenshots/member3/UP-TC-22_pass.png` |
| `UP-TC-23` | `UN-TC-113` | Xem lịch sử đăng ký học phần | Medium | **Pass** | Trang lịch sử đăng ký hiển thị 2 dòng dữ liệu, không có lỗi hệ thống. | - | `screenshots/member3/UP-TC-23_pass.png` |
| `UP-TC-24` | `UN-TC-114` | Xem danh sách học phần đã đăng ký của sinh viên | Medium | **Pass** | Danh sách học phần hiển thị 16 học phần đã đăng ký. | - | `screenshots/member3/UP-TC-24_pass.png` |
| `UP-TC-25` | `UN-TC-115` | Xem danh sách lớp học phần đang mở đăng ký | High | **Pass** | Hiển thị đủ mã lớp, tên môn, số tín chỉ, lịch học, phòng học và sĩ số. | - | `screenshots/member3/UP-TC-25_pass.png` |
| `UP-TC-26` | `UN-TC-116` | Xem chi tiết lớp học phần: giảng viên và lịch học | Low | **Pass** | Trang chi tiết (`/sv/courses/15`) hiển thị đầy đủ giảng viên và lịch học. | - | `screenshots/member3/UP-TC-26_pass.png` |
| `UP-TC-27` | `UN-TC-117` | Xem chi tiết lớp học phần: tỷ trọng điểm thành phần (`CourseGradingPolicy`) | Low | **Fail** | Trang chi tiết (`/sv/courses/15`) không hiển thị tỷ trọng điểm thành phần (QT/GK/CK). | `BUG-UP-TC-27` | `screenshots/member3/UP-TC-27_fail.png` |
| `UP-TC-28` | `UN-TC-118` | Xem kết quả học tập và điểm tổng kết học phần | High | **Blocked** | Trang kết quả học tập của `SV002` chưa có dữ liệu điểm nào để kiểm tra. | Chờ GV nhập điểm cho `SV002` | `screenshots/member3/UP-TC-28_blocked.png` |
| `UP-TC-29` | `UN-TC-119` | Điểm tổng kết và điểm chữ nằm trong phạm vi hợp lệ | Medium | **Blocked** | Trang kết quả học tập của `SV002` chưa có dữ liệu điểm để đối chiếu miền giá trị. | Chờ GV nhập điểm cho `SV002` | `screenshots/member3/UP-TC-29_blocked.png` |
| `UP-TC-30` | `UN-TC-120` | Điểm tổng kết khớp công thức trọng số 20/30/50 | High | **Blocked** | Trang kết quả học tập của `SV002` chưa có điểm QT, GK, CK để kiểm tra công thức. | Chờ GV nhập điểm cho `SV002` | `screenshots/member3/UP-TC-30_blocked.png` |
| `UP-TC-31` | `UN-TC-121` | Hiển thị điểm tổng kết khi sinh viên chưa có điểm cuối kỳ | Medium | **Blocked** | Tài khoản `SV002` chưa có dữ liệu điểm thành phần để kiểm tra trạng thái thiếu điểm CK. | Chờ GV nhập điểm cho `SV002` | `screenshots/member3/UP-TC-31_blocked.png` |
| `UP-TC-32` | `UN-TC-122` | Xem thông báo hệ thống dành cho sinh viên | Low | **Pass** | Trang thông báo (`/sv/notifications`) hiển thị bình thường, không có lỗi. | - | `screenshots/member3/UP-TC-32_pass.png` |
| `UP-TC-33` | `UN-TC-123` | Thông báo sắp xếp theo thời gian giảm dần | Low | **Pass** | Có 2 thông báo, sắp xếp đúng thứ tự thời gian giảm dần (mới nhất lên đầu). | - | `screenshots/member3/UP-TC-33_pass.png` |
| `UP-TC-34` | `UN-TC-124` | Truy cập thời khóa biểu khi chưa đăng nhập | High | **Pass** | Cả `/sv/schedule` và `/sv` đều tự động chuyển hướng về trang `/login`. | - | `screenshots/member3/UP-TC-34_pass.png` |
| `UP-TC-35` | `UN-TC-125` | Truy cập kết quả học tập khi chưa đăng nhập | High | **Pass** | Truy cập trực tiếp `/sv/grades` bị chuyển hướng về `/login`. | - | `screenshots/member3/UP-TC-35_pass.png` |
| `UP-TC-36` | `UN-TC-126` | Sinh viên không được truy cập trang quản trị và giảng viên | High | **Pass** | Sinh viên bị chặn (403 / chuyển hướng) khi mở `/admin/dashboard` và `/gv`. | - | `screenshots/member3/UP-TC-36_pass.png` |
| `UP-TC-37` | `UN-TC-127` | Đăng xuất và không thể quay lại trang sinh viên | High | **Pass** | Đăng xuất thành công về `/login`, truy cập lại `/sv/schedule` bị đẩy về `/login`. | - | `screenshots/member3/UP-TC-37_pass.png` |
| `UP-TC-38` | `UN-TC-128` | Menu sinh viên có đủ các mục chính | Low | **Pass** | Menu hiển thị đủ: Thời khóa biểu, Lịch sử đăng ký, Kết quả học tập, Thông báo. | - | `screenshots/member3/UP-TC-38_pass.png` |
| `UP-TC-39` | `UN-TC-129` | Các trang trong menu sinh viên mở được, không báo lỗi | Medium | **Pass** | Toàn bộ 7 trang trong menu sinh viên đều tải bình thường, không lỗi 404/500. | - | `screenshots/member3/UP-TC-39_pass.png` |
| `UP-TC-40` | `UN-TC-130` | Truy cập chi tiết lớp học phần không tồn tại | Low | **Pass** | Mở `/sv/courses/99999999` chuyển hướng an toàn về `/sv`, không lộ lỗi hệ thống. | - | `screenshots/member3/UP-TC-40_pass.png` |

---

## 4. Chi tiết Lỗi phát hiện (Defect Log)

### `[BUG-UP-TC-27]` Trang chi tiết lớp học phần không hiển thị tỷ trọng điểm thành phần
* **Test Case liên quan:** `UP-TC-27` (`UN-TC-117`)
* **Mức độ nghiêm trọng (Severity):** Minor / Low
* **URL tái hiện:** `https://uniportal-sg.onrender.com/sv/courses/15`
* **Các bước tái hiện:**
  1. Đăng nhập hệ thống bằng tài khoản sinh viên `SV002` / `123456`.
  2. Truy cập mục **Danh sách học phần** (`/sv/courses`).
  3. Nhấn vào chi tiết một lớp học phần bất kỳ (`/sv/courses/15`).
* **Kết quả thực tế:** Trang chỉ hiển thị thông tin giảng viên và lịch học, thiếu hoàn toàn mục hiển thị tỷ trọng điểm thành phần (Quá trình / Giữa kỳ / Cuối kỳ).
* **Kết quả mong đợi:** Hiển thị rõ chính sách và tỷ trọng điểm thành phần (`CourseGradingPolicy`, ví dụ: QT 20%, GK 30%, CK 50%) của lớp học phần.
* **Bằng chứng:** `screenshots/member3/UP-TC-27_fail.png`
