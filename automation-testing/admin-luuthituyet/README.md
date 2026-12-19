# UniPortal – Hệ thống đăng ký học phần

Ứng dụng web hoàn chỉnh được chuyển từ bộ giao diện Google Stitch (`stitch_uniportal_ng_nh_p_h_th_ng.zip`).
Backend **Spring Boot 3 (Java 21)**, **Spring Security** (phân quyền ADMIN / GIẢNG VIÊN / SINH VIÊN),
**Spring Data JPA**, cơ sở dữ liệu **MySQL 8**. Giao diện Thymeleaf giữ nguyên cấu trúc, màu sắc, font và
hệ design token của Stitch (Tailwind + Inter + Material Symbols).

## 1. Yêu cầu

- JDK 21
- Maven 3.9+
- MySQL 8.x (chạy trên `localhost:3306`, hoặc đặt biến môi trường `DB_URL`, `DB_USER`, `DB_PASS`)

Database `uniportal` được tự tạo khi ứng dụng khởi động (`createDatabaseIfNotExist=true`). Bảng được Hibernate tạo/cập nhật tự động (`ddl-auto=update`).

## 2. Chạy ứng dụng

```bash
cd uniportal
DB_USER=root DB_PASS=your_password mvn spring-boot:run
```

Mở trình duyệt: <http://localhost:8080>

**Tài khoản quản trị ban đầu** (được tạo tự động khi chưa có): `admin` / `Admin@123`.
Đổi bằng biến môi trường `ADMIN_USERNAME` / `ADMIN_PASSWORD` trước lần chạy đầu, hoặc đổi trong **Cài đặt hệ thống**.

## 3. Quy trình thiết lập dữ liệu (dữ liệu thật, không có dữ liệu mẫu)

Hệ thống không nạp dữ liệu giả. Quản trị viên nhập theo thứ tự:

1. **Quản lý khoa** → thêm các khoa.
2. **Quản lý ngành** → thêm ngành thuộc khoa.
3. **Quản lý môn học** → thêm học phần (tín chỉ, loại, khoa, tiên quyết nếu có).
4. **Quản lý học kỳ** → thêm học kỳ, đặt đợt đăng ký (ngày bắt đầu/kết thúc), tín chỉ tối thiểu/tối đa, tick **Đặt làm học kỳ đang đăng ký**.
5. **Quản lý lớp học phần** → mở lớp cho học kỳ: giảng viên, sĩ số, thứ, tiết, phòng.
6. **Quản lý giảng viên** / **Quản lý sinh viên** → thêm hồ sơ. Nhập mật khẩu nếu muốn cấp tài khoản ngay; nếu không, sinh viên tự kích hoạt tại `/register` bằng mã sinh viên đã có trong hồ sơ (họ tên phải khớp).
7. Sinh viên đăng nhập → **Đăng ký học phần** (đợt đăng ký đang mở). Giảng viên đăng nhập → **Lớp học phần** → **Nhập điểm**.

## 4. Nghiệp vụ được kiểm tra ở máy chủ (`EnrollmentService`)

Khi đăng ký: còn trong đợt đăng ký; lớp thuộc học kỳ đang mở; chưa đăng ký lớp đó hoặc học phần đó ở lớp khác;
không trùng lịch (cùng thứ, giao tiết); không vượt tín chỉ tối đa; còn chỗ (khóa bi quan trên dòng lớp học phần,
tránh vượt sĩ số khi nhiều người đăng ký cùng lúc); đã đạt học phần tiên quyết (tổng kết ≥ 4.0).
Khi hủy: chỉ trong đợt đăng ký, chỉ đăng ký của chính mình. Lịch sử giữ lại các lần hủy.

Điểm tổng kết = 40% giữa kỳ + 60% cuối kỳ, xếp loại A/B/C/D/F.

## 5. Phân quyền

| Vai trò | Đường dẫn gốc | Chức năng chính |
|---|---|---|
| Quản trị (ADMIN) | `/admin` | Dashboard, CRUD tài khoản / sinh viên / giảng viên / khoa / ngành / môn / học kỳ / lớp học phần, quản lý và hủy đăng ký, báo cáo sĩ số, cài đặt |
| Giảng viên (LECTURER) | `/gv` | Tổng quan, lớp phụ trách, danh sách sinh viên, nhập điểm, lịch giảng dạy, thông báo, hồ sơ |
| Sinh viên (STUDENT) | `/sv` | Tổng quan, danh sách học phần, đăng ký/hủy, xác nhận, thời khóa biểu, lịch sử, kết quả học tập, thông báo, hồ sơ |

Giảng viên chỉ thao tác trên lớp mình phụ trách; sinh viên chỉ xem và thao tác trên dữ liệu của chính mình (được kiểm tra ở máy chủ).

## 6. Ánh xạ 57 màn hình Stitch → route → template

Bản thiết kế gốc của từng màn hình được sao chép vào `src/main/resources/static/stitch/<tên-thư-mục>/code.html`
(kèm `screen.png`) để đối chiếu trực tiếp; xem thêm `academic_saas/DESIGN.md`.

| Thư mục Stitch | Route | Template | Vai trò |
|---|---|---|---|
| `c_i_t_h_th_ng_c_ng_qu_n_tr_h_th_ng` | `/admin/settings` | `templates/admin/form.html` | Admin - Cài đặt hệ thống |
| `c_u_h_nh_t_ng_k_h_c_ph_n_c_ng_qu_n_tr_h_th_ng` | `/admin/config/registration` | `templates/admin/form.html` | Admin - Cấu hình đợt đăng ký (học kỳ đang mở) |
| `ch_nh_s_a_t_i_kho_n_c_ng_qu_n_tr_h_th_ng` | `/admin/accounts/{id}/edit` | `templates/admin/form.html` | Admin - Sửa tài khoản |
| `ch_nh_s_a_th_ng_tin_gi_ng_vi_n_c_ng_qu_n_tr_h_th_ng` | `/admin/lecturers/{id}/edit` | `templates/admin/form.html` | Admin - Sửa giảng viên |
| `ch_nh_s_a_th_ng_tin_h_c_k_c_ng_qu_n_tr_h_th_ng` | `/admin/semesters/{id}/edit` | `templates/admin/form.html` | Admin - Sửa học kỳ |
| `ch_nh_s_a_th_ng_tin_khoa_c_ng_qu_n_tr_h_th_ng` | `/admin/faculties/{id}/edit` | `templates/admin/form.html` | Admin - Sửa khoa |
| `ch_nh_s_a_th_ng_tin_l_p_h_c_ph_n_c_ng_qu_n_tr_h_th_ng` | `/admin/sections/{id}/edit` | `templates/admin/form.html` | Admin - Sửa lớp học phần |
| `ch_nh_s_a_th_ng_tin_m_n_h_c_c_ng_qu_n_tr_h_th_ng` | `/admin/subjects/{id}/edit` | `templates/admin/form.html` | Admin - Sửa môn học |
| `ch_nh_s_a_th_ng_tin_ng_nh_c_ng_qu_n_tr_h_th_ng` | `/admin/majors/{id}/edit` | `templates/admin/form.html` | Admin - Sửa ngành |
| `ch_nh_s_a_th_ng_tin_sinh_vi_n_c_ng_qu_n_tr_h_th_ng` | `/admin/students/{id}/edit` | `templates/admin/form.html` | Admin - Sửa sinh viên |
| `chi_ti_t_gi_ng_vi_n_c_ng_qu_n_tr_h_th_ng` | `/admin/lecturers/{id}` | `templates/admin/detail.html` | Admin - Chi tiết giảng viên |
| `chi_ti_t_h_c_k_c_ng_qu_n_tr_h_th_ng` | `/admin/semesters/{id}` | `templates/admin/detail.html` | Admin - Chi tiết học kỳ |
| `chi_ti_t_h_c_ph_n_c_ng_ng_k_h_c_ph_n` | `/sv/courses/{id}` | `templates/student/section-detail.html` | SV - Chi tiết lớp học phần |
| `chi_ti_t_khoa_c_ng_qu_n_tr_h_th_ng` | `/admin/faculties/{id}` | `templates/admin/detail.html` | Admin - Chi tiết khoa |
| `chi_ti_t_l_p_h_c_ph_n_c_ng_qu_n_tr_h_th_ng` | `/admin/sections/{id}` | `templates/admin/detail.html` | Admin - Chi tiết lớp học phần |
| `chi_ti_t_l_p_h_c_ph_n_danh_s_ch_sinh_vi_n_c_ng_th_ng_tin_gi_ng_vi_n` | `/gv/classes/{id}` | `templates/lecturer/roster.html` | GV - Danh sách sinh viên lớp |
| `chi_ti_t_l_p_h_c_ph_n_nh_p_i_m_c_ng_th_ng_tin_gi_ng_vi_n` | `/gv/classes/{id}/grades` | `templates/lecturer/grades.html` | GV - Nhập điểm |
| `chi_ti_t_m_n_h_c_c_ng_qu_n_tr_h_th_ng` | `/admin/subjects/{id}` | `templates/admin/detail.html` | Admin - Chi tiết môn học |
| `chi_ti_t_ng_nh_c_ng_qu_n_tr_h_th_ng` | `/admin/majors/{id}` | `templates/admin/detail.html` | Admin - Chi tiết ngành |
| `chi_ti_t_sinh_vi_n_c_ng_qu_n_tr_h_th_ng` | `/admin/students/{id}` | `templates/admin/detail.html` | Admin - Chi tiết sinh viên |
| `danh_s_ch_h_c_ph_n_c_ng_ng_k_h_c_ph_n` | `/sv/courses` | `templates/student/courses.html` | SV - Danh sách học phần (lọc, tìm kiếm) |
| `dashboard_qu_n_tr_o_t_o_c_ng_qu_n_tr_h_th_ng` | `/admin` | `templates/admin/dashboard.html` | Admin - Dashboard |
| `h_s_c_nh_n_c_ng_ng_k_h_c_ph_n` | `/sv/profile` | `templates/student/profile.html` | SV - Hồ sơ cá nhân |
| `h_s_c_nh_n_c_ng_th_ng_tin_gi_ng_vi_n` | `/gv/profile` | `templates/lecturer/profile.html` | GV - Hồ sơ cá nhân |
| `k_t_qu_h_c_t_p_c_ng_ng_k_h_c_ph_n` | `/sv/grades` | `templates/student/grades.html` | SV - Kết quả học tập |
| `kh_i_ph_c_m_t_kh_u_c_ng_ng_k_h_c_ph_n` | `/forgot-password` | `templates/auth/forgot.html` | Khôi phục mật khẩu |
| `l_ch_gi_ng_d_y_c_ng_th_ng_tin_gi_ng_vi_n` | `/gv/schedule` | `templates/lecturer/schedule.html` | GV - Lịch giảng dạy |
| `l_ch_s_ng_k_h_c_ph_n_c_ng_ng_k_h_c_ph_n` | `/sv/history` | `templates/student/history.html` | SV - Lịch sử đăng ký |
| `l_p_h_c_ph_n_c_ng_th_ng_tin_gi_ng_vi_n` | `/gv/classes` | `templates/lecturer/classes.html` | GV - Lớp học phần |
| `ng_k_h_c_ph_n_c_ng_ng_k_h_c_ph_n` | `/sv/register` | `templates/student/register.html` | SV - Đăng ký / hủy học phần |
| `ng_k_h_c_ph_n_th_nh_c_ng_c_ng_ng_k_h_c_ph_n` | `/sv/register/success` | `templates/student/success.html` | SV - Đăng ký thành công |
| `ng_k_t_i_kho_n_c_ng_ng_k_h_c_ph_n` | `/register` | `templates/auth/register.html` | Kích hoạt tài khoản sinh viên |
| `ng_nh_p_c_ng_ng_k_h_c_ph_n` | `/login` | `templates/auth/login.html` | Đăng nhập (mọi vai trò) |
| `qu_n_l_gi_ng_vi_n_c_ng_qu_n_tr_h_th_ng` | `/admin/lecturers` | `templates/admin/list.html` | Admin - Quản lý giảng viên |
| `qu_n_l_h_c_k_c_ng_qu_n_tr_h_th_ng` | `/admin/semesters` | `templates/admin/list.html` | Admin - Quản lý học kỳ |
| `qu_n_l_khoa_c_ng_qu_n_tr_h_th_ng` | `/admin/faculties` | `templates/admin/list.html` | Admin - Quản lý khoa |
| `qu_n_l_l_p_h_c_ph_n_c_ng_qu_n_tr_h_th_ng` | `/admin/sections` | `templates/admin/list.html` | Admin - Quản lý lớp học phần |
| `qu_n_l_m_n_h_c_c_ng_qu_n_tr_h_th_ng` | `/admin/subjects` | `templates/admin/list.html` | Admin - Quản lý môn học |
| `qu_n_l_ng_k_h_c_ph_n_c_ng_qu_n_tr_h_th_ng` | `/admin/enrollments` | `templates/admin/list.html` | Admin - Quản lý đăng ký (hủy) |
| `qu_n_l_ng_nh_c_ng_qu_n_tr_h_th_ng` | `/admin/majors` | `templates/admin/list.html` | Admin - Quản lý ngành |
| `qu_n_l_sinh_vi_n_c_ng_qu_n_tr_h_th_ng` | `/admin/students` | `templates/admin/list.html` | Admin - Quản lý sinh viên |
| `qu_n_l_t_i_kho_n_c_ng_qu_n_tr_h_th_ng` | `/admin/accounts` | `templates/admin/list.html` | Admin - Quản lý tài khoản |
| `t_ng_quan_gi_ng_vi_n_c_ng_th_ng_tin_gi_ng_vi_n` | `/gv` | `templates/lecturer/home.html` | GV - Tổng quan |
| `t_o_t_i_kho_n_m_i_c_ng_qu_n_tr_h_th_ng` | `/admin/accounts/new` | `templates/admin/form.html` | Admin - Tạo tài khoản |
| `th_i_kh_a_bi_u_c_ng_ng_k_h_c_ph_n` | `/sv/schedule` | `templates/student/schedule.html` | SV - Thời khóa biểu |
| `th_m_gi_ng_vi_n_m_i_c_ng_qu_n_tr_h_th_ng` | `/admin/lecturers/new` | `templates/admin/form.html` | Admin - Thêm giảng viên |
| `th_m_h_c_k_m_i_c_ng_qu_n_tr_h_th_ng` | `/admin/semesters/new` | `templates/admin/form.html` | Admin - Thêm học kỳ |
| `th_m_khoa_m_i_c_ng_qu_n_tr_h_th_ng` | `/admin/faculties/new` | `templates/admin/form.html` | Admin - Thêm khoa |
| `th_m_l_p_h_c_ph_n_m_i_c_ng_qu_n_tr_h_th_ng` | `/admin/sections/new` | `templates/admin/form.html` | Admin - Thêm lớp học phần |
| `th_m_m_n_h_c_m_i_c_ng_qu_n_tr_h_th_ng` | `/admin/subjects/new` | `templates/admin/form.html` | Admin - Thêm môn học |
| `th_m_ng_nh_m_i_c_ng_qu_n_tr_h_th_ng` | `/admin/majors/new` | `templates/admin/form.html` | Admin - Thêm ngành |
| `th_m_sinh_vi_n_c_ng_qu_n_tr_h_th_ng` | `/admin/students/new` | `templates/admin/form.html` | Admin - Thêm sinh viên |
| `th_ng_b_o_c_ng_ng_k_h_c_ph_n` | `/sv/notifications` | `templates/student/notifications.html` | SV - Thông báo |
| `th_ng_b_o_c_ng_th_ng_tin_gi_ng_vi_n` | `/gv/notifications` | `templates/lecturer/notifications.html` | GV - Thông báo |
| `th_ng_k_b_o_c_o_c_ng_qu_n_tr_h_th_ng` | `/admin/reports` | `templates/admin/list.html` | Admin - Thống kê báo cáo |
| `trang_ch_sinh_vi_n_c_ng_ng_k_h_c_ph_n` | `/sv` | `templates/student/home.html` | SV - Tổng quan |
| `x_c_nh_n_ng_k_h_c_ph_n_c_ng_ng_k_h_c_ph_n` | `/sv/register/{id}/confirm` | `templates/student/confirm.html` | SV - Xác nhận đăng ký |
## 7. Ghi chú về mức độ hoàn thiện (đọc trước khi triển khai)

- **Giữ nguyên thiết kế:** sidebar, header, màu, font, card, bảng và form của Stitch được giữ nguyên ở các màn hình đăng nhập/đăng ký/khôi phục, và dùng làm khung cho mọi màn hình portal (lấy từ đúng màn hình tham chiếu của từng vai trò).
- **Khung CRUD dùng chung cho quản trị:** các màn hình *Thêm / Sửa / Chi tiết* của danh mục dùng chung một khung (cùng màu, font, card, bảng của Stitch) để đảm bảo mọi nhóm dữ liệu đều có CRUD đầy đủ, thay vì sao chép từng biến thể bố cục. Nếu cần từng bố cục riêng, có thể tách template theo từng màn hình.
- **Thông báo** được suy ra từ dữ liệu đăng ký và điểm thật (không có bảng thông báo riêng).
- **Quên mật khẩu:** hệ thống chưa cấu hình gửi email. Yêu cầu được ghi vào nhật ký ứng dụng; Phòng Đào tạo đặt lại mật khẩu trong *Quản lý tài khoản*. Cần tích hợp gửi email và token đặt lại trước khi đưa vào sản xuất.
- **Đăng ký tài khoản sinh viên:** ô "Khoa / Viện" chỉ dùng để hiển thị theo thiết kế, không lưu vào hồ sơ.
- **Lịch học:** mỗi lớp học phần hiện có một buổi học cố định (thứ + tiết + phòng). Nếu một lớp có nhiều buổi trong tuần, cần bổ sung bảng buổi học.
- **Liên kết pháp lý ở chân trang** (Privacy Policy, Terms, Help Desk, Contact) vẫn là liên kết giữ chỗ từ thiết kế gốc.
- **Biểu đồ lượt truy cập** trong Stitch (dữ liệu mẫu theo tháng) không được đưa vào vì không có nguồn dữ liệu thật; thay bằng thống kê sĩ số thật trên Dashboard.
- **Xác minh:** mã được viết và kiểm tra cấu trúc (cân bằng thẻ HTML, cú pháp biểu thức Thymeleaf, package Java, tên phương thức repository), nhưng **chưa được biên dịch hay chạy** trong môi trường phát triển này. Chạy `mvn clean compile` trước tiên và báo lại nếu có lỗi.
