# Autotest Giảng viên của dodinhviet

Bộ Pytest dành cho cycle AIO Tests **UN-CY-3**. Mỗi bài trong [test_lecturer.py](tests/test_lecturer.py) tương ứng một mã Jira, từ **UN-TC-71** đến **UN-TC-90**. Suite chạy qua các trang và biểu mẫu của ứng dụng. Ca PDF lưu bản in bằng Chrome headless rồi đối chiếu nội dung tệp.

Xem [bộ 50 Autotest Giảng viên cho UN-CY-6](un-cy-6/README.md) để chạy các ca UN-TC-138 đến UN-TC-187 và demo ca PDF.

## Chạy từ đầu trên Windows

1. Tải repo GitHub nhóm về và mở PowerShell tại thư mục gốc, nơi có **website/** và **automation-testing/**. Chọn nhánh có thư mục này trước khi chạy.
2. Kiểm tra đã có **JDK 21**, **Maven**, **Python 3.12** và **Google Chrome**. Các lệnh `java -version`, `mvn -version` và `python --version` giúp kiểm tra môi trường. Maven cần nhận đúng JDK 21 qua `JAVA_HOME`.
3. Tạo môi trường Python và cài thư viện một lần.

   ```powershell
   python -m venv .venv
   .\.venv\Scripts\python.exe -m pip install -r automation-testing/lecturer-dodinhviet/requirements.txt
   ```

4. Kiểm tra danh sách trước khi chạy. Pytest phải hiển thị **20 tests collected**.

   ```powershell
   .\.venv\Scripts\python.exe -m pytest automation-testing/lecturer-dodinhviet --collect-only -q
   ```

5. Chạy đủ 20 case.

   ```powershell
   .\.venv\Scripts\python.exe automation-testing/lecturer-dodinhviet/run_local.py
   ```

   Script build Spring Boot trong **website/**, khởi động ứng dụng ở địa chỉ loopback trên cổng tạm với H2 trong bộ nhớ, chạy Pytest rồi tắt ứng dụng. Dữ liệu mẫu được nạp mới ở mỗi lần chạy. Tài khoản và bài tập dùng trong suite thuộc cơ sở dữ liệu thử nghiệm này.

6. Đọc kết quả ở cuối Terminal. Báo cáo JUnit nằm tại **automation-testing/lecturer-dodinhviet/reports/lecturer-junit.xml**. Log khởi động UniPortal nằm tại **reports/uniportal-local.log** trong cùng thư mục. Mở **Jira → Cycles → UN-CY-3 → Execution** để đối chiếu mã case và kết quả đã ghi.

Muốn chạy lại riêng ca nhập điểm ngoài khoảng 0–10, thêm `-- -k UN_TC_75` sau lệnh ở bước 5. Nếu Chrome nằm ngoài vị trí cài mặc định, đặt `UNIPORTAL_CHROME` bằng đường dẫn đầy đủ tới `chrome.exe` trước khi chạy.

## Đọc các trạng thái

**Passed** nghĩa là hành vi quan sát được đáp ứng các điều kiện kiểm tra. **Failed** nghĩa là ít nhất một điều kiện không đạt. **Skipped** có lý do ở cuối log Pytest. Hai ca sau tương ứng với trạng thái **Blocked** trong Jira khi dùng bản UniPortal hiện tại.

| Mã Jira | Lý do |
|---|---|
| UN-TC-76 | Trang Nhập điểm chưa có chức năng nhập bảng điểm Excel. |
| UN-TC-83 | Trang Bài tập chưa có thao tác gia hạn theo từng sinh viên. |

Để trình bày trên lớp, mở file test trên GitHub, chạy lệnh ở bước 5 rồi chỉ dòng tổng kết. Trong Jira, mở cùng mã case ở tab **Execution** để xem **Actual result** đã ghi.
