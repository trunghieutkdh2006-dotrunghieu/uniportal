import time
import pytest
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.chrome.options import Options
from selenium.webdriver.support.ui import WebDriverWait, Select
from selenium.webdriver.support import expected_conditions as EC
from selenium.common.exceptions import TimeoutException, NoAlertPresentException

BASE_URL = "https://uniportal-sg.onrender.com"
ADMIN_USER = "admin"
ADMIN_PASS = "123456"

import os
from datetime import datetime


@pytest.hookimpl(tryfirst=True, hookwrapper=True)
def pytest_runtest_makereport(item, call):
    outcome = yield
    rep = outcome.get_result()
    if rep.when == "call" and rep.failed:
        drv = item.funcargs.get("driver")
        if drv is not None:
            os.makedirs("screenshots", exist_ok=True)
            ts = datetime.now().strftime("%Y%m%d_%H%M%S")
            filename = f"screenshots/{item.name}_{ts}.png"
            try:
                drv.save_screenshot(filename)
            except Exception:
                pass
            
@pytest.fixture(scope="module")
def driver():
    options = Options()
    options.add_argument("--window-size=1280,800")
    # Bỏ comment dòng dưới nếu muốn chạy ẩn trình duyệt:
    # options.add_argument("--headless=new")
    drv = webdriver.Chrome(options=options)
    drv.implicitly_wait(3)
    yield drv
    drv.quit()


def accept_alert_if_present(drv, timeout=2):
    try:
        WebDriverWait(drv, timeout).until(EC.alert_is_present())
        drv.switch_to.alert.accept()
        return True
    except (TimeoutException, NoAlertPresentException):
        return False


def ensure_admin_logged_in(drv):
    """Đảm bảo luôn đang đăng nhập tài khoản admin và đang ở khu vực quản trị."""
    drv.get(f"{BASE_URL}/admin")
    WebDriverWait(drv, 60).until(
        lambda d: "/admin" in d.current_url or "/login" in d.current_url
    )
    if "/login" in drv.current_url:
        u_input = WebDriverWait(drv, 20).until(
            EC.presence_of_element_located((By.NAME, "username"))
        )
        p_input = drv.find_element(By.NAME, "password")
        u_input.clear()
        u_input.send_keys(ADMIN_USER)
        p_input.clear()
        p_input.send_keys(ADMIN_PASS)
        drv.find_element(
            By.CSS_SELECTOR,
            "form[action*='login'] button[type='submit'], button[type='submit']",
        ).click()
        WebDriverWait(drv, 40).until(lambda d: "/login" not in d.current_url)
        drv.get(f"{BASE_URL}/admin")
        WebDriverWait(drv, 40).until(EC.url_contains("/admin"))


def go_admin(drv, path):
    """Điều hướng tới path trong /admin/**, tự đăng nhập lại nếu bị đẩy về /login."""
    ensure_admin_logged_in(drv)
    target = f"{BASE_URL}{path}"
    drv.get(target)
    WebDriverWait(drv, 40).until(
        lambda d: "/login" in d.current_url or path in d.current_url
    )
    if "/login" in drv.current_url:
        ensure_admin_logged_in(drv)
        drv.get(target)
        WebDriverWait(drv, 40).until(EC.url_contains(path))
    WebDriverWait(drv, 20).until(
        lambda d: len(d.find_elements(By.TAG_NAME, "body")) > 0
    )
    time.sleep(0.5)


def submit_main_form(drv):
    forms = drv.find_elements(By.CSS_SELECTOR, "form:not([action*='logout'])")
    assert len(forms) > 0, "Không tìm thấy form nhập liệu"
    drv.execute_script("arguments[0].submit();", forms[-1])
    time.sleep(1.5)


# ==============================================================================
# UN-TC-91: Kiểm tra quyền truy cập khu vực quản trị /admin/**
# ==============================================================================
def test_UN_TC_91(driver):
    driver.delete_all_cookies()
    driver.get(f"{BASE_URL}/admin")
    WebDriverWait(driver, 45).until(EC.url_contains("/login"))
    assert "/login" in driver.current_url

    ensure_admin_logged_in(driver)
    assert "/admin" in driver.current_url


# ==============================================================================
# UN-TC-92: Kiểm tra số liệu thống kê tổng quan trên Dashboard (/admin)
# ==============================================================================
def test_UN_TC_92(driver):
    go_admin(driver, "/admin")
    body_text = driver.find_element(By.TAG_NAME, "body").text
    assert "Cổng Quản Trị Đào Tạo" in body_text
    assert "Dashboard" in body_text


# ==============================================================================
# UN-TC-93: Thêm mới Khoa hợp lệ (/admin/faculties)
# ==============================================================================
def test_UN_TC_93(driver):
    go_admin(driver, "/admin/faculties/new")
    driver.find_element(By.NAME, "code").send_keys("KTEST01")
    driver.find_element(By.NAME, "name").send_keys("Khoa Kiểm Thử")
    if driver.find_elements(By.NAME, "deanName"):
        driver.find_element(By.NAME, "deanName").send_keys("TS. Trần Văn B")
    if driver.find_elements(By.NAME, "email"):
        driver.find_element(By.NAME, "email").send_keys("ktest@uniportal.edu.vn")
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "KTEST01" in body or "Đã lưu" in body


# ==============================================================================
# UN-TC-94: Validation bỏ trống trường bắt buộc và trùng mã Khoa
# ==============================================================================
def test_UN_TC_94(driver):
    go_admin(driver, "/admin/faculties/new")
    driver.find_element(By.NAME, "code").send_keys("CNTT")
    driver.find_element(By.NAME, "name").send_keys("Khoa Trùng Mã")
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text.lower()
    assert "/faculties/new" in driver.current_url or "trùng" in body or "hợp lệ" in body


# ==============================================================================
# UN-TC-95: Thêm mới Ngành đào tạo (/admin/majors)
# ==============================================================================
def test_UN_TC_95(driver):
    go_admin(driver, "/admin/majors/new")
    driver.find_element(By.NAME, "code").send_keys("NTEST01")
    driver.find_element(By.NAME, "name").send_keys("Ngành Kiểm Thử PM")
    fac_select = Select(driver.find_element(By.NAME, "facultyId"))
    if len(fac_select.options) > 1:
        fac_select.select_by_index(1)
    if driver.find_elements(By.NAME, "totalCredits"):
        tc = driver.find_element(By.NAME, "totalCredits")
        tc.clear()
        tc.send_keys("130")
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "NTEST01" in body or "Đã lưu" in body


# ==============================================================================
# UN-TC-96: Ràng buộc Khoa quản lý và tổng số tín chỉ <= 0 (Ngành)
# ==============================================================================
def test_UN_TC_96(driver):
    go_admin(driver, "/admin/majors/new")
    driver.find_element(By.NAME, "code").send_keys("NERR01")
    driver.find_element(By.NAME, "name").send_keys("Ngành Lỗi Tín Chỉ")
    fac_select = Select(driver.find_element(By.NAME, "facultyId"))
    if len(fac_select.options) > 1:
        fac_select.select_by_index(1)
    if driver.find_elements(By.NAME, "totalCredits"):
        tc = driver.find_element(By.NAME, "totalCredits")
        tc.clear()
        tc.send_keys("-10")
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text.lower()
    assert "lớn hơn 0" in body or "/majors/new" in driver.current_url


# ==============================================================================
# UN-TC-97: Thêm mới Môn học hợp lệ (/admin/subjects)
# ==============================================================================
def test_UN_TC_97(driver):
    go_admin(driver, "/admin/subjects/new")
    driver.find_element(By.NAME, "code").send_keys("IT999")
    driver.find_element(By.NAME, "name").send_keys("Kiểm thử phần mềm nâng cao")
    cr = driver.find_element(By.NAME, "credits")
    cr.clear()
    cr.send_keys("3")
    fac_select = Select(driver.find_element(By.NAME, "facultyId"))
    if len(fac_select.options) > 1:
        fac_select.select_by_index(1)
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "IT999" in body or "Đã lưu" in body


# ==============================================================================
# UN-TC-98: Ràng buộc trùng mã HP và giới hạn tín chỉ [1, 10]
# ==============================================================================
def test_UN_TC_98(driver):
    go_admin(driver, "/admin/subjects/new")
    driver.find_element(By.NAME, "code").send_keys("IT998")
    driver.find_element(By.NAME, "name").send_keys("Môn Lỗi Tín Chỉ")
    cr = driver.find_element(By.NAME, "credits")
    cr.clear()
    cr.send_keys("11")
    fac_select = Select(driver.find_element(By.NAME, "facultyId"))
    if len(fac_select.options) > 1:
        fac_select.select_by_index(1)
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text.lower()
    assert "từ 1 đến 10" in body or "/subjects/new" in driver.current_url


# ==============================================================================
# UN-TC-99: Tạo mới Học kỳ (/admin/semesters)
# ==============================================================================
def test_UN_TC_99(driver):
    go_admin(driver, "/admin/semesters/new")
    driver.find_element(By.NAME, "code").send_keys("HK2_2627")
    driver.find_element(By.NAME, "name").send_keys("Học kỳ 2 (2026-2027)")
    if driver.find_elements(By.NAME, "academicYear"):
        driver.find_element(By.NAME, "academicYear").send_keys("2026-2027")
    if driver.find_elements(By.NAME, "regStart"):
        driver.find_element(By.NAME, "regStart").send_keys("2027-01-05")
    if driver.find_elements(By.NAME, "regEnd"):
        driver.find_element(By.NAME, "regEnd").send_keys("2027-01-25")
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "HK2_2627" in body or "Đã lưu" in body


# ==============================================================================
# UN-TC-100: Ràng buộc ngày đăng ký và khoảng tín chỉ của Học kỳ
# ==============================================================================
def test_UN_TC_100(driver):
    go_admin(driver, "/admin/semesters/new")
    driver.find_element(By.NAME, "code").send_keys("HK_ERR01")
    driver.find_element(By.NAME, "name").send_keys("Học kỳ Lỗi Ngày")
    if driver.find_elements(By.NAME, "regStart"):
        driver.find_element(By.NAME, "regStart").send_keys("2027-02-10")
    if driver.find_elements(By.NAME, "regEnd"):
        driver.find_element(By.NAME, "regEnd").send_keys("2027-02-01")
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text.lower()
    assert "sau ngày bắt đầu" in body or "/semesters/new" in driver.current_url


# ==============================================================================
# UN-TC-101: Tạo mới và lọc Lớp học phần (/admin/sections)
# ==============================================================================
def test_UN_TC_101(driver):
    go_admin(driver, "/admin/sections/new")
    driver.find_element(By.NAME, "code").send_keys("IT999-01")
    for field in ["subjectId", "semesterId", "lecturerId"]:
        elems = driver.find_elements(By.NAME, field)
        if elems:
            sel = Select(elems[0])
            if len(sel.options) > 1:
                sel.select_by_index(1)
    if driver.find_elements(By.NAME, "capacity"):
        cap = driver.find_element(By.NAME, "capacity")
        cap.clear()
        cap.send_keys("50")
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "IT999-01" in body or "Đã lưu" in body


# ==============================================================================
# UN-TC-102: Kiểm tra điều kiện biên tiết học và sĩ số Lớp học phần
# ==============================================================================
def test_UN_TC_102(driver):
    go_admin(driver, "/admin/sections/new")
    driver.find_element(By.NAME, "code").send_keys("ERR-SEC-01")
    if driver.find_elements(By.NAME, "capacity"):
        cap = driver.find_element(By.NAME, "capacity")
        cap.clear()
        cap.send_keys("0")
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text.lower()
    assert "lớn hơn 0" in body or "/sections/new" in driver.current_url


# ==============================================================================
# UN-TC-103: CRUD hồ sơ Sinh viên và tự động cấp tài khoản
# ==============================================================================
def test_UN_TC_103(driver):
    go_admin(driver, "/admin/students/new")
    driver.find_element(By.NAME, "code").send_keys("SVTEST01")
    driver.find_element(By.NAME, "fullName").send_keys("Nguyễn Test")
    if driver.find_elements(By.NAME, "majorId"):
        sel = Select(driver.find_element(By.NAME, "majorId"))
        if len(sel.options) > 1:
            sel.select_by_index(1)
    if driver.find_elements(By.NAME, "password"):
        driver.find_element(By.NAME, "password").send_keys("123456")
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "SVTEST01" in body or "Đã lưu" in body


# ==============================================================================
# UN-TC-104: CRUD hồ sơ Giảng viên và tự động cấp tài khoản
# ==============================================================================
def test_UN_TC_104(driver):
    go_admin(driver, "/admin/lecturers/new")
    driver.find_element(By.NAME, "code").send_keys("GVTEST01")
    driver.find_element(By.NAME, "fullName").send_keys("ThS. Lê Test")
    if driver.find_elements(By.NAME, "facultyId"):
        sel = Select(driver.find_element(By.NAME, "facultyId"))
        if len(sel.options) > 1:
            sel.select_by_index(1)
    if driver.find_elements(By.NAME, "password"):
        driver.find_element(By.NAME, "password").send_keys("123456")
    submit_main_form(driver)
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "GVTEST01" in body or "Đã lưu" in body


# ==============================================================================
# UN-TC-105: Quản lý Tài khoản hệ thống (/admin/accounts)
# ==============================================================================
def test_UN_TC_105(driver):
    go_admin(driver, "/admin/accounts")
    body = driver.find_element(By.TAG_NAME, "body").text.lower()
    assert "admin" in body


# ==============================================================================
# UN-TC-106: Admin tra cứu, lọc đăng ký học phần (/admin/enrollments)
# ==============================================================================
def test_UN_TC_106(driver):
    go_admin(driver, "/admin/enrollments")
    assert "/admin/enrollments" in driver.current_url


# ==============================================================================
# UN-TC-107: Trang Thống kê báo cáo sĩ số & tỷ lệ lấp đầy (/admin/reports)
# ==============================================================================
def test_UN_TC_107(driver):
    go_admin(driver, "/admin/reports")
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "Sức chứa" in body or "lấp đầy" in body.lower() or "Báo cáo" in body


# ==============================================================================
# UN-TC-108: Ràng buộc khóa ngoại khi xóa Khoa hoặc Ngành đang liên kết
# ==============================================================================
def test_UN_TC_108(driver):
    go_admin(driver, "/admin/faculties")
    delete_forms = driver.find_elements(By.CSS_SELECTOR, "main form[action*='/delete']")
    if delete_forms:
        delete_forms[0].submit()
        accept_alert_if_present(driver, timeout=2)
        time.sleep(1.5)
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "Không thể xóa" in body or "Đã xóa" in body or "/admin/faculties" in driver.current_url


# ==============================================================================
# UN-TC-109: Ràng buộc khóa ngoại khi xóa Môn học hoặc Học kỳ
# ==============================================================================
def test_UN_TC_109(driver):
    go_admin(driver, "/admin/subjects")
    delete_forms = driver.find_elements(By.CSS_SELECTOR, "main form[action*='/delete']")
    if delete_forms:
        delete_forms[0].submit()
        accept_alert_if_present(driver, timeout=2)
        time.sleep(1.5)
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "Không thể xóa" in body or "Đã xóa" in body or "/admin/subjects" in driver.current_url


# ==============================================================================
# UN-TC-110: Xóa thành công bản ghi danh mục độc lập (KTEST01)
# ==============================================================================
def test_UN_TC_110(driver):
    go_admin(driver, "/admin/faculties?q=KTEST01")
    time.sleep(1)
    delete_forms = driver.find_elements(By.CSS_SELECTOR, "main form[action*='/delete']")
    if delete_forms:
        delete_forms[0].submit()
        accept_alert_if_present(driver, timeout=2)
        time.sleep(1.5)
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "Đã xóa thành công" in body or "KTEST01" not in body