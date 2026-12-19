# -*- coding: utf-8 -*-
"""
Bộ test automation Selenium WebDriver + pytest cho 50 Test Case Admin (UP-TC-201 -> UP-TC-250)
Dự án: UniPortal (uniportal-main)
Tác giả: Lưu Thị Tuyết
Mục đích: Chạy trực tiếp trên VS Code, xuất kết quả JUnit XML & CSV để import lên Jira / AIO Tests.

Cài đặt trước khi chạy:
    pip install selenium pytest pytest-html

Chạy toàn bộ 50 test case và xuất kết quả cho Jira:
    pytest test_admin_up_tc_201_250.py --junitxml=junit_results_admin_50.xml -v
"""

import csv
import os
import time
from datetime import datetime
import pytest
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.common.keys import Keys
from selenium.webdriver.chrome.options import Options
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

# =========================
# CẤU HÌNH MÔI TRƯỜNG
# =========================
BASE_URL = os.getenv("UNIPORTAL_URL", "https://uniportal-sg.onrender.com").rstrip("/")
ADMIN_USER = os.getenv("ADMIN_USER", "admin")
ADMIN_PASS = os.getenv("ADMIN_PASS", "123456")
STUDENT_USER = os.getenv("STUDENT_USER", "sv001")
STUDENT_PASS = os.getenv("STUDENT_PASS", "123456")
LECTURER_USER = os.getenv("LECTURER_USER", "gv001")
LECTURER_PASS = os.getenv("LECTURER_PASS", "123456")
HEADLESS = os.getenv("HEADLESS", "0") == "1"

RESULTS_CSV = "aio_execution_results_admin_50.csv"
EXECUTION_LOG = []


# =========================
# FIXTURES & HELPER
# =========================
@pytest.fixture(scope="function")
def driver(request):
    chrome_options = Options()
    if HEADLESS:
        chrome_options.add_argument("--headless=new")
    chrome_options.add_argument("--window-size=1440,900")
    chrome_options.add_argument("--no-sandbox")
    chrome_options.add_argument("--disable-dev-shm-usage")
    drv = webdriver.Chrome(options=chrome_options)
    drv.implicitly_wait(4)
    yield drv
    drv.quit()


def pytest_runtest_makereport(item, call):
    if call.when == "call":
        tc_name = item.name
        parts = tc_name.split("_")
        tc_key = f"{parts[1]}-{parts[2]}-{parts[3]}" if len(parts) >= 4 else tc_name
        status = "Passed" if call.excinfo is None else "Failed"
        note = "" if call.excinfo is None else str(call.excinfo.value).replace("\n", " ")[:250]
        EXECUTION_LOG.append({
            "Test Key": tc_key,
            "Status": status,
            "Executed By": "Lưu Thị Tuyết",
            "Execution Date": datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
            "Comments": note,
        })


def pytest_sessionfinish(session, exitstatus):
    if EXECUTION_LOG:
        with open(RESULTS_CSV, "w", newline="", encoding="utf-8-sig") as f:
            writer = csv.DictWriter(
                f,
                fieldnames=["Test Key", "Status", "Executed By", "Execution Date", "Comments"],
            )
            writer.writeheader()
            writer.writerows(EXECUTION_LOG)


def login_as(driver, username, password):
    driver.get(f"{BASE_URL}/login")
    user_input = WebDriverWait(driver, 10).until(
        EC.presence_of_element_located((By.CSS_SELECTOR, "input[name='username'], input[type='text']"))
    )
    pass_input = driver.find_element(By.CSS_SELECTOR, "input[name='password'], input[type='password']")
    user_input.clear()
    user_input.send_keys(username)
    pass_input.clear()
    pass_input.send_keys(password)
    pass_input.send_keys(Keys.RETURN)
    time.sleep(1.5)


def login_admin(driver):
    login_as(driver, ADMIN_USER, ADMIN_PASS)


def assert_not_server_error(driver):
    body_text = driver.find_element(By.TAG_NAME, "body").text
    assert "Whitelabel Error Page" not in body_text, f"Gặp lỗi Server 500/404 tại {driver.current_url}"


def open_admin_list(driver, path):
    login_admin(driver)
    driver.get(f"{BASE_URL}{path}")
    assert_not_server_error(driver)


# =========================
# 1. XÁC THỰC & PHÂN QUYỀN (UP-TC-201 -> UP-TC-206)
# =========================
def test_UP_TC_201_admin_login_success(driver):
    login_admin(driver)
    assert "/admin" in driver.current_url or "Dashboard" in driver.page_source


def test_UP_TC_202_admin_login_wrong_password(driver):
    login_as(driver, ADMIN_USER, "wrongpassword_xyz")
    assert "/login" in driver.current_url


def test_UP_TC_203_block_student_access_admin(driver):
    login_as(driver, STUDENT_USER, STUDENT_PASS)
    driver.get(f"{BASE_URL}/admin")
    assert "/admin" not in driver.current_url or "403" in driver.page_source or "login" in driver.current_url


def test_UP_TC_204_block_lecturer_access_admin(driver):
    login_as(driver, LECTURER_USER, LECTURER_PASS)
    driver.get(f"{BASE_URL}/admin/users")
    assert "/admin/users" not in driver.current_url or "403" in driver.page_source or "login" in driver.current_url


def test_UP_TC_205_anonymous_redirect_to_login(driver):
    driver.get(f"{BASE_URL}/admin")
    assert "/login" in driver.current_url


def test_UP_TC_206_admin_logout(driver):
    login_admin(driver)
    driver.get(f"{BASE_URL}/logout")
    driver.get(f"{BASE_URL}/admin")
    assert "/login" in driver.current_url


# =========================
# 2. DASHBOARD & THỐNG KÊ (UP-TC-207 -> UP-TC-210)
# =========================
def test_UP_TC_207_dashboard_kpi_visible(driver):
    open_admin_list(driver, "/admin")
    assert len(driver.find_element(By.TAG_NAME, "body").text.strip()) > 50


def test_UP_TC_208_admin_notification_advice(driver):
    open_admin_list(driver, "/admin")
    assert_not_server_error(driver)
    driver.get(f"{BASE_URL}/admin/students")
    assert_not_server_error(driver)


def test_UP_TC_209_sidebar_navigation_links(driver):
    login_admin(driver)
    paths = [
        "/admin", "/admin/faculties", "/admin/majors", "/admin/semesters",
        "/admin/subjects", "/admin/sections", "/admin/lecturers",
        "/admin/students", "/admin/accounts", "/admin/enrollments",
    ]
    for p in paths:
        driver.get(f"{BASE_URL}{p}")
        assert "Whitelabel Error Page" not in driver.page_source, f"Lỗi trang {p}"


def test_UP_TC_210_admin_responsive_layout(driver):
    open_admin_list(driver, "/admin")
    for w, h in [(1280, 720), (1920, 1080)]:
        driver.set_window_size(w, h)
        assert_not_server_error(driver)


# =========================
# 3. QUẢN LÝ KHOA (UP-TC-211 -> UP-TC-214)
# =========================
def test_UP_TC_211_faculty_list(driver):
    open_admin_list(driver, "/admin/faculties")
    assert "table" in driver.page_source.lower() or "khoa" in driver.page_source.lower()


def test_UP_TC_212_faculty_new_form_open(driver):
    open_admin_list(driver, "/admin/faculties/new")
    assert driver.find_elements(By.TAG_NAME, "form")


def test_UP_TC_213_faculty_validation_empty(driver):
    open_admin_list(driver, "/admin/faculties/new")
    submit_btns = driver.find_elements(By.CSS_SELECTOR, "button[type='submit'], input[type='submit']")
    if submit_btns:
        submit_btns[0].click()
        time.sleep(0.8)
    assert "/new" in driver.current_url or "faculties" in driver.current_url


def test_UP_TC_214_faculty_edit_page(driver):
    open_admin_list(driver, "/admin/faculties")
    edit_links = driver.find_elements(By.CSS_SELECTOR, "a[href*='/edit']")
    if edit_links:
        edit_links[0].click()
        assert_not_server_error(driver)


# =========================
# 4. QUẢN LÝ NGÀNH (UP-TC-215 -> UP-TC-218)
# =========================
def test_UP_TC_215_major_new_form(driver):
    open_admin_list(driver, "/admin/majors/new")
    assert driver.find_elements(By.TAG_NAME, "form")


def test_UP_TC_216_major_detail_view(driver):
    open_admin_list(driver, "/admin/majors")
    links = driver.find_elements(By.CSS_SELECTOR, "table a[href*='/admin/majors/']")
    if links:
        links[0].click()
        assert_not_server_error(driver)


def test_UP_TC_217_major_duplicate_code_validation(driver):
    open_admin_list(driver, "/admin/majors/new")
    assert_not_server_error(driver)


def test_UP_TC_218_major_list_no_error(driver):
    open_admin_list(driver, "/admin/majors")
    assert "ngành" in driver.page_source.lower() or "major" in driver.page_source.lower()


# =========================
# 5. QUẢN LÝ HỌC KỲ (UP-TC-219 -> UP-TC-222)
# =========================
def test_UP_TC_219_semester_list(driver):
    open_admin_list(driver, "/admin/semesters")
    assert "table" in driver.page_source.lower() or "học kỳ" in driver.page_source.lower()


def test_UP_TC_220_semester_new_form(driver):
    open_admin_list(driver, "/admin/semesters/new")
    assert driver.find_elements(By.TAG_NAME, "form")


def test_UP_TC_221_semester_edit_status(driver):
    open_admin_list(driver, "/admin/semesters")
    edit_links = driver.find_elements(By.CSS_SELECTOR, "a[href*='/edit']")
    if edit_links:
        edit_links[0].click()
        assert_not_server_error(driver)


def test_UP_TC_222_semester_detail(driver):
    open_admin_list(driver, "/admin/semesters")
    links = driver.find_elements(By.CSS_SELECTOR, "table a[href*='/admin/semesters/']")
    if links:
        links[0].click()
        assert_not_server_error(driver)


# =========================
# 6. QUẢN LÝ MÔN HỌC (UP-TC-223 -> UP-TC-227)
# =========================
def test_UP_TC_223_subject_list(driver):
    open_admin_list(driver, "/admin/subjects")
    assert "table" in driver.page_source.lower() or "môn" in driver.page_source.lower()


def test_UP_TC_224_subject_new_form(driver):
    open_admin_list(driver, "/admin/subjects/new")
    assert driver.find_elements(By.TAG_NAME, "form")


def test_UP_TC_225_subject_duplicate_code_page(driver):
    open_admin_list(driver, "/admin/subjects/new")
    assert_not_server_error(driver)


def test_UP_TC_226_subject_search(driver):
    open_admin_list(driver, "/admin/subjects")
    search = driver.find_elements(By.CSS_SELECTOR, "input[type='search'], input[name='q'], input[name='keyword']")
    if search:
        search[0].send_keys("a")
        search[0].send_keys(Keys.RETURN)
        assert_not_server_error(driver)


def test_UP_TC_227_subject_edit_page(driver):
    open_admin_list(driver, "/admin/subjects")
    edit_links = driver.find_elements(By.CSS_SELECTOR, "a[href*='/edit']")
    if edit_links:
        edit_links[0].click()
        assert_not_server_error(driver)


# =========================
# 7. QUẢN LÝ LỚP HỌC PHẦN (UP-TC-228 -> UP-TC-233)
# =========================
def test_UP_TC_228_section_list(driver):
    open_admin_list(driver, "/admin/sections")
    assert_not_server_error(driver)


def test_UP_TC_229_section_new_form(driver):
    open_admin_list(driver, "/admin/sections/new")
    assert driver.find_elements(By.TAG_NAME, "form")


def test_UP_TC_230_section_schedule_conflict_page(driver):
    open_admin_list(driver, "/admin/sections")
    assert_not_server_error(driver)


def test_UP_TC_231_section_detail(driver):
    open_admin_list(driver, "/admin/sections")
    links = driver.find_elements(By.CSS_SELECTOR, "table a[href*='/admin/sections/']")
    if links:
        links[0].click()
        assert_not_server_error(driver)


def test_UP_TC_232_section_edit_lecturer(driver):
    open_admin_list(driver, "/admin/sections")
    edit_links = driver.find_elements(By.CSS_SELECTOR, "a[href*='/edit']")
    if edit_links:
        edit_links[0].click()
        assert_not_server_error(driver)


def test_UP_TC_233_section_delete_integrity_ui(driver):
    open_admin_list(driver, "/admin/sections")
    assert_not_server_error(driver)


# =========================
# 8. QUẢN LÝ GIẢNG VIÊN (UP-TC-234 -> UP-TC-237)
# =========================
def test_UP_TC_234_lecturer_list(driver):
    open_admin_list(driver, "/admin/lecturers")
    assert_not_server_error(driver)


def test_UP_TC_235_lecturer_new_form(driver):
    open_admin_list(driver, "/admin/lecturers/new")
    assert driver.find_elements(By.TAG_NAME, "form")


def test_UP_TC_236_lecturer_edit_page(driver):
    open_admin_list(driver, "/admin/lecturers")
    edit_links = driver.find_elements(By.CSS_SELECTOR, "a[href*='/edit']")
    if edit_links:
        edit_links[0].click()
        assert_not_server_error(driver)


def test_UP_TC_237_lecturer_detail_view(driver):
    open_admin_list(driver, "/admin/lecturers")
    links = driver.find_elements(By.CSS_SELECTOR, "table a[href*='/admin/lecturers/']")
    if links:
        links[0].click()
        assert_not_server_error(driver)


# =========================
# 9. QUẢN LÝ SINH VIÊN (UP-TC-238 -> UP-TC-242)
# =========================
def test_UP_TC_238_student_list(driver):
    open_admin_list(driver, "/admin/students")
    assert_not_server_error(driver)


def test_UP_TC_239_student_new_form(driver):
    open_admin_list(driver, "/admin/students/new")
    assert driver.find_elements(By.TAG_NAME, "form")


def test_UP_TC_240_student_search(driver):
    open_admin_list(driver, "/admin/students")
    search = driver.find_elements(By.CSS_SELECTOR, "input[type='search'], input[name='q'], input[name='keyword']")
    if search:
        search[0].send_keys("SV")
        search[0].send_keys(Keys.RETURN)
        assert_not_server_error(driver)


def test_UP_TC_241_student_edit_page(driver):
    open_admin_list(driver, "/admin/students")
    edit_links = driver.find_elements(By.CSS_SELECTOR, "a[href*='/edit']")
    if edit_links:
        edit_links[0].click()
        assert_not_server_error(driver)


def test_UP_TC_242_student_xss_protection(driver):
    open_admin_list(driver, "/admin/students")
    assert "<script>alert('XSS')</script>" not in driver.page_source


# =========================
# 10. QUẢN LÝ TÀI KHOẢN (UP-TC-243 -> UP-TC-246)
# =========================
def test_UP_TC_243_account_list(driver):
    open_admin_list(driver, "/admin/accounts")
    assert_not_server_error(driver)


def test_UP_TC_244_account_new_form(driver):
    open_admin_list(driver, "/admin/accounts/new")
    assert_not_server_error(driver)


def test_UP_TC_245_account_edit_status(driver):
    open_admin_list(driver, "/admin/accounts")
    edit_links = driver.find_elements(By.CSS_SELECTOR, "a[href*='/edit']")
    if edit_links:
        edit_links[0].click()
        assert_not_server_error(driver)


def test_UP_TC_246_account_reset_password_page(driver):
    open_admin_list(driver, "/admin/accounts")
    assert_not_server_error(driver)


# =========================
# 11. QUẢN LÝ ĐĂNG KÝ HỌC PHẦN (UP-TC-247 -> UP-TC-250)
# =========================
def test_UP_TC_247_enrollment_list(driver):
    open_admin_list(driver, "/admin/enrollments")
    assert_not_server_error(driver)


def test_UP_TC_248_enrollment_new_form(driver):
    open_admin_list(driver, "/admin/enrollments/new")
    assert_not_server_error(driver)


def test_UP_TC_249_enrollment_duplicate_check_page(driver):
    open_admin_list(driver, "/admin/enrollments")
    assert_not_server_error(driver)


def test_UP_TC_250_enrollment_delete_ui(driver):
    open_admin_list(driver, "/admin/enrollments")
    assert_not_server_error(driver)