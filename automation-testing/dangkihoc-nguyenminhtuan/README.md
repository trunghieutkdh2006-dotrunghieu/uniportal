# Kiểm thử tự động Đăng ký học phần - Nguyễn Minh Tuấn (A51376)
- Cycle: UN-CY-11 (UN-TC-281 đến UN-TC-330 — 50 test case)
- Kết quả: 40 Passed, 6 Failed, 4 Blocked
- Lỗi chính: BUG-UP-02 (UN-TC-300, 301, 302, 304), NumberFormatException `faculty=abc` (UN-TC-286), GET confirm lớp đầy (UN-TC-297)
- Chạy test: `py -m pytest test_dangkihoc_aio.py --tb=short --junitxml=junit_results.xml`