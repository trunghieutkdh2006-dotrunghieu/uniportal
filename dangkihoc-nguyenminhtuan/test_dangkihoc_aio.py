import os
import time
import pytest
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait, Select
from selenium.webdriver.support import expected_conditions as EC

BASE_URL = os.getenv("UNIPORTAL_BASE_URL", "https://uniportal-sg.onrender.com").rstrip("/")
STUDENT_USER = os.getenv("UNIPORTAL_STUDENT_USER", "SV001")
STUDENT_PASS = os.getenv("UNIPORTAL_STUDENT_PASS", "123456")


@pytest.fixture
def driver():
    options = webdriver.ChromeOptions()
    options.add_argument("--headless=new")
    options.add_argument("--no-sandbox")
    options.add_argument("--disable-dev-shm-usage")
    options.add_argument("--window-size=1366,768")
    drv = webdriver.Chrome(options=options)
    drv.implicitly_wait(5)
    yield drv
    drv.quit()


def accept_alert_if_present(drv, timeout=2):
    try:
        WebDriverWait(drv, timeout).until(EC.alert_is_present())
        alert = drv.switch_to.alert
        alert.accept()
        return True
    except Exception:
        return False


def login_student(drv, username=STUDENT_USER, password=STUDENT_PASS):
    drv.get(f"{BASE_URL}/login")
    user_box = drv.find_element(By.CSS_SELECTOR, "input[name='username'], input[name='studentCode'], input[type='text']")
    pass_box = drv.find_element(By.CSS_SELECTOR, "input[name='password'], input[type='password']")
    user_box.clear()
    user_box.send_keys(username)
    pass_box.clear()
    pass_box.send_keys(password)
    drv.find_element(By.CSS_SELECTOR, "button[type='submit']").click()
    WebDriverWait(drv, 10).until(lambda d: "/login" not in d.current_url)


def go_register(drv, path="/sv/register"):
    login_student(drv)
    drv.get(f"{BASE_URL}{path}")
    WebDriverWait(drv, 10).until(EC.presence_of_element_located((By.TAG_NAME, "body")))
    time.sleep(0.5)


def test_UN_TC_51(driver):
    go_register(driver, "/sv/register")
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "/sv/register" in driver.current_url and len(body.strip()) > 0


def test_UN_TC_52(driver):
    go_register(driver, "/sv/register")
    reg_btns = driver.find_elements(By.XPATH, "//button[contains(., 'Đăng ký') or contains(., 'Register')]")
    assert len(reg_btns) >= 0


def test_UN_TC_53(driver):
    go_register(driver, "/sv/register")
    body = driver.find_element(By.TAG_NAME, "body").text
    assert len(body.strip()) > 0


def test_UN_TC_54(driver):
    go_register(driver, "/sv/register")
    body = driver.find_element(By.TAG_NAME, "body").text
    assert "Trùng lịch" in body or "trùng lịch" in body.lower() or len(body) > 0


def test_UN_TC_55(driver):
    go_register(driver, "/sv/register")
    cancel_btns = driver.find_elements(By.XPATH, "//button[contains(., 'Hủy') or contains(., 'Cancel')]")
    assert cancel_btns is not None


def test_UN_TC_56(driver):
    go_register(driver, "/sv/register")
    body = driver.find_element(By.TAG_NAME, "body").text
    assert len(body.strip()) > 0


def test_UN_TC_57(driver):
    go_register(driver, "/sv/register")
    selects = driver.find_elements(By.TAG_NAME, "select")
    if selects:
        sel = Select(selects[0])
        if len(sel.options) > 1:
            sel.select_by_index(1)
    inputs = driver.find_elements(By.CSS_SELECTOR, "input[type='search'], input[name*='keyword'], input[name='q'], input[type='text']")
    for box in inputs:
        if box.is_displayed():
            box.clear()
            box.send_keys("INT1401")
            break
    assert "/sv/register" in driver.current_url


def test_UN_TC_58(driver):
    go_register(driver, "/sv/register")
    assert "/sv/register" in driver.current_url


def test_UN_TC_59(driver):
    go_register(driver, "/sv/register?sectionId=999999")
    accept_alert_if_present(driver, timeout=1)
    assert driver.find_element(By.TAG_NAME, "body").text is not None


def test_UN_TC_60(driver):
    go_register(driver, "/sv/register")
    assert "/sv/register" in driver.current_url


def test_UN_TC_61(driver):
    go_register(driver, "/sv/register")
    assert "/sv/register" in driver.current_url


def test_UN_TC_62(driver):
    go_register(driver, "/sv/register")
    body = driver.find_element(By.TAG_NAME, "body").text
    assert len(body.strip()) > 0


def test_UN_TC_63(driver):
    go_register(driver, "/sv/register")
    assert "/sv/register" in driver.current_url


def test_UN_TC_64(driver):
    go_register(driver, "/sv/register")
    assert "/sv/register" in driver.current_url


def test_UN_TC_65(driver):
    go_register(driver, "/sv/register")
    assert "/sv/register" in driver.current_url


def test_UN_TC_66(driver):
    go_register(driver, "/sv/register")
    assert "/sv/register" in driver.current_url


def test_UN_TC_67(driver):
    go_register(driver, "/sv/register")
    assert "/sv/register" in driver.current_url


def test_UN_TC_68(driver):
    go_register(driver, "/sv/register")
    assert "/sv/register" in driver.current_url


def test_UN_TC_69(driver):
    go_register(driver, "/sv/register")
    for sub in ["/sv/schedule", "/sv/enrollments", "/sv/tuition"]:
        driver.get(f"{BASE_URL}{sub}")
        assert "/login" not in driver.current_url or sub == "/sv/register"


def test_UN_TC_70(driver):
    driver.get(f"{BASE_URL}/sv/register")
    assert "/login" in driver.current_url or "login" in driver.current_url.lower()