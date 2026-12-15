# Page Objects / UI Locators

Dự án kiểm thử tự động **UniPortal** áp dụng kiến trúc **Helper-based Automation** thay vì tách rời từng lớp Page Object Model (POM) độc lập.

* Toàn bộ các bộ định vị phần tử giao diện (`Locators` - XPath, CSS Selector, ID) và các hàm thao tác dùng chung cho các trang (**Đăng nhập**, **Cổng Sinh viên**, **Cổng Giảng viên**, **Cổng Quản trị**) được đóng gói tập trung trong tệp **`tests/test_helper.py`** để tối ưu hóa tốc độ bảo trì và tái sử dụng cho 20 kịch bản kiểm thử (`test_UP_TC_01.py` đến `test_UP_TC_20.py`).
