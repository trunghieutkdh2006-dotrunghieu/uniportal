# Autotest Giảng viên – UN-CY-6

Bộ 50 ca cho phân hệ Giảng viên UniPortal, từ **UN-TC-138** đến **UN-TC-187**.
Script khởi động ứng dụng trên `127.0.0.1` với H2 trong bộ nhớ và dữ liệu giả lập, rồi tắt ứng dụng khi kết thúc.
Mỗi lượt chạy in kết quả và lưu tệp trong một thư mục riêng dưới `un-cy-6/reports/`.

## Chuẩn bị trên Windows

1. Mở PowerShell và tải repo nhóm. Nếu đã có bản clone, cập nhật nhánh `main` rồi mở PowerShell ở thư mục có `website` và `automation-testing`.

   ```powershell
   git clone https://github.com/trunghieutkdh2006-dotrunghieu/uniportal.git
   Set-Location .\uniportal
   ```

2. Chuẩn bị **Python 3.12**, **Maven**, **JDK 21** theo cấu hình mặc định của `website/pom.xml` và **Google Chrome**. Kiểm tra `java -version`, `mvn -version` và `python --version` trong cùng cửa sổ. `mvn -version` cần hiển thị đúng JDK.

3. Cài thư viện Python trong môi trường riêng.

   ```powershell
   $suite = 'automation-testing/lecturer-dodinhviet/un-cy-6'
   python -m venv .venv
   $python = '.\.venv\Scripts\python.exe'
   & $python -m pip install -r "$suite/requirements.txt"
   $env:PYTHONIOENCODING = 'utf-8'
   ```

4. Build UniPortal. Lệnh tạo `website/target/uniportal-1.0.0.jar`.

   ```powershell
   mvn -f website/pom.xml '-DskipTests' package
   ```

   Trên máy dùng **JDK 17**, phần Giảng viên đã được kiểm lại với lệnh sau. Đặt `JAVA_HOME` hoặc `PATH` để Maven và script dùng cùng JDK.

   ```powershell
   mvn -f website/pom.xml '-Djava.version=17' '-DskipTests' package
   ```

## Chạy đủ 50 ca

Trong cùng cửa sổ PowerShell, ở thư mục gốc của repo.

```powershell
& $python "$suite/run_cycle.py"
```

Mỗi dòng hiện mã Jira, trạng thái và kết quả quan sát. `Passed` nghĩa là điều kiện kiểm tra đạt, `Failed` nghĩa là kết quả đã quan sát khác mong đợi, `Blocked` nghĩa là thiếu điều kiện để kết luận. Cuối lượt chạy có tổng từng trạng thái. Mở `results.json` trong thư mục mà script in ở dòng `Kết quả lượt chạy` để xem đủ chi tiết.

## Demo ca UN-TC-187 trước lớp

1. Trên GitHub, mở `run_cycle.py`, tìm hàm `export_section_pdf`. Ca này kiểm tra báo cáo của một lớp có bài đã được chấm.
2. Trong PowerShell, chạy riêng ca PDF.

   ```powershell
   & $python "$suite/run_cycle.py" --case UN-TC-187
   ```

3. Khi thấy `UN-TC-187 Passed`, mở PDF trong thư mục vừa in ở đầu lượt chạy. Có thể dùng lệnh sau ngay sau khi chạy demo.

   ```powershell
   $latest = Get-ChildItem "$suite/reports" -Directory |
       Sort-Object LastWriteTime -Descending | Select-Object -First 1
   Invoke-Item (Join-Path $latest.FullName 'UN-TC-187-test-print.pdf')
   ```

4. Chỉ vào **Mã lớp `LA2401`**, **Tên bài tập `GV50 BTVN-PDF-A`** và **Điểm TB `9.00`** trong PDF. Script tạo một bài nộp thử, chấm 9 điểm, dùng Chrome lưu PDF rồi đọc lại ba giá trị để đối chiếu.
5. Mở **Jira → AIO Tests → Cycles → UN-CY-6 → Execution**, tìm **UN-TC-187** và mở **Execution steps**. Đối chiếu **Expected result**, **Actual result** và **Passed** với PDF.

## Nếu lệnh báo lỗi hoặc Blocked

- Xem `server.log` và `diagnostics.log` (nếu có) trong thư mục của lượt chạy. Dùng `--jar <đường-dẫn>` nếu đã build JAR ở thư mục khác.
- Nếu Chrome nằm ngoài thư mục cài mặc định, đặt `$env:UNIPORTAL_CHROME` bằng đường dẫn đầy đủ đến `chrome.exe` rồi chạy lại.
- Kết quả chạy được lưu trên máy. Nhóm có thể cập nhật Jira bằng mẫu **Execute offline** của cycle nếu cần ghi nhận lượt kiểm thử mới.
