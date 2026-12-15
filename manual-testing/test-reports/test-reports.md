# Báo cáo Tổng kết Kiểm thử (Test Summary Report) - Hệ thống UniPortal

* **Dự án:** Hệ thống Quản lý Đào tạo Trực tuyến UniPortal (v1.0)
* **Môi trường kiểm thử:** `https://uniportal-sg.onrender.com`
* **Công cụ quản lý:** AIO Tests (Run 1)
* **Người thực hiện:** Do Trung Hieu
* **Ngày báo cáo:** 15/12/2026

---

## 1. Thống kê tổng quan kết quả kiểm thử (Test Metrics)

| Chỉ số thống kê | Số lượng | Tỷ lệ (%) | Ghi chú |
| :--- | :---: | :---: | :--- |
| **Tổng số Test Case thực thi** | **20** | **100%** | Toàn bộ kịch bản từ `UN-TC-1` đến `UN-TC-20` |
| **Passed (Đạt)** | **16** | **80%** | Các luồng nghiệp vụ chính hoạt động ổn định |
| **Failed (Lỗi)** | **2** | **10%** | `UN-TC-5` (`BUG-01`), `UN-TC-18` (`BUG-02`) |
| **Blocked (Bị chặn)** | **2** | **10%** | `UN-TC-6` (`BUG-03`), `UN-TC-20` (`BUG-04`) |

---

## 2. Phân tích kết quả theo từng phân hệ (Module Breakdown)

| Phân hệ (Component) | Tổng TC | Passed | Failed | Blocked | Đánh giá chất lượng |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Authentication & Security** | 7 | 6 | 0 | 1 | Tốt (`UN-TC-6` Blocked do thiếu SMTP) |
| **Profile (Hồ sơ cá nhân)** | 2 | 1 | 1 | 0 | Cần sửa lỗi kiểm soát dung lượng ảnh > 10MB (`UN-TC-5`) |
| **Enrollment (Đăng ký học phần)** | 3 | 3 | 0 | 0 | Đạt 100%, chặn trùng lịch chính xác |
| **Schedule & Assignments (SV)** | 2 | 2 | 0 | 0 | Đạt 100%, hiển thị TKB và nộp bài ổn định |
| **Lecturer Portal & Grading** | 3 | 2 | 1 | 0 | Cần bổ sung kiểm tra dữ liệu biên điểm `[0, 10]` (`UN-TC-18`) |
| **Admin CRUD & Notifications** | 2 | 1 | 0 | 1 | CRUD ổn định; gửi email hàng loạt Blocked do thiếu SMTP |

---

## 3. Tóm tắt các lỗi trọng tâm cần khắc phục (Key Defects)

1. **`BUG-01` (`UN-TC-5` - Failed):** Khi tải lên tệp ảnh đại diện vượt quá 10MB (`15MB`), hệ thống chưa hiển thị thông báo lỗi thân thiện theo đúng kỳ vọng của `GlobalUploadExceptionHandler`.
2. **`BUG-02` (`UN-TC-18` - Failed):** Chức năng nhập điểm của Giảng viên chưa chặn triệt để các giá trị nằm ngoài khoảng hợp lệ `[0, 10]` (như `12.5` hoặc `-2`).
3. **`BUG-03` & `BUG-04` (`UN-TC-6`, `UN-TC-20` - Blocked):** Hai chức năng liên quan đến gửi email (khôi phục mật khẩu và gửi cảnh báo đào tạo hàng loạt) chưa thể kiểm thử hoàn tất do môi trường triển khai chưa cấu hình máy chủ gửi thư (SMTP).

---

## 4. Kết luận & Kiến nghị (Conclusion & Recommendations)

* **Kết luận:** Hệ thống **UniPortal v1.0** đạt tỷ lệ **80% Passed (16/20)**, đáp ứng tốt các luồng nghiệp vụ cốt lõi (đăng nhập, phân quyền, đăng ký học phần, xem thời khóa biểu, nộp bài tập và quản trị danh mục).
* **Kiến nghị trước khi nghiệm thu chính thức:**
  * Đội ngũ phát triển cần ưu tiên khắc phục 2 lỗi **Failed** (`BUG-01` và `BUG-02`) về kiểm tra dữ liệu đầu vào (validation).
  * Cấu hình bổ sung dịch vụ gửi email (SMTP) trên môi trường triển khai để mở khóa và kiểm thử lại 2 trường hợp **Blocked** (`UN-TC-6`, `UN-TC-20`).
