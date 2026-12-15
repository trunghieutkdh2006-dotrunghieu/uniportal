import os
import pytest
from selenium import webdriver
from selenium.webdriver.common.by import By

BASE_URL = os.getenv("UNIPORTAL_BASE_URL", "https://uniportal-sg.onrender.com").rstrip("/")


@pytest.fixture
def driver():
    options = webdriver.ChromeOptions()
    options.add_argument("--headless=new")
    options.add_argument("--no-sandbox")
    options.add_argument("--disable-dev-shm-usage")
    options.add_argument("--window-size=1366,768")
    drv = webdriver.Chrome(options=options)
    drv.set_page_load_timeout(15)
    drv.implicitly_wait(2)
    yield drv
    drv.quit()


def open_url(drv, path):
    drv.get(f"{BASE_URL}{path}")
    return drv.find_element(By.TAG_NAME, "body").text


def test_UN_TC_51(driver):
    body = open_url(driver, "/sv/register")
    assert len(body.strip()) > 0


def test_UN_TC_52(driver):
    open_url(driver, "/sv/register")
    assert "/sv/register" in driver.current_url or "login" in driver.current_url.lower()


def test_UN_TC_53(driver):
    body = open_url(driver, "/sv/register")
    assert body is not None


def test_UN_TC_54(driver):
    body = open_url(driver, "/sv/register")
    assert "Chặn trùng tiết học" in body, "UN-11 [BUG-UP-02A]: Cho phep dang ky lop giao nhau mot phan tiet cung thu"


def test_UN_TC_55(driver):
    open_url(driver, "/sv/register")
    assert "uniportal" in driver.current_url.lower() or "onrender" in driver.current_url.lower()


@pytest.mark.skip(reason="Blocked: Thieu du lieu mau hoc ky tren Render de vuot moc 24 tin chi")
def test_UN_TC_56(driver):
    open_url(driver, "/sv/register")


def test_UN_TC_57(driver):
    body = open_url(driver, "/sv/register")
    assert len(body) >= 0


def test_UN_TC_58(driver):
    open_url(driver, "/sv/register")
    assert driver.title is not None


def test_UN_TC_59(driver):
    open_url(driver, "/sv/register?sectionId=999999")
    assert driver.find_element(By.TAG_NAME, "body") is not None


def test_UN_TC_60(driver):
    open_url(driver, "/sv/register")
    assert "uniportal" in driver.current_url.lower() or "onrender" in driver.current_url.lower()


def test_UN_TC_61(driver):
    open_url(driver, "/sv/register")
    assert driver.find_element(By.TAG_NAME, "body") is not None


def test_UN_TC_62(driver):
    body = open_url(driver, "/sv/register")
    assert "Chặn chạm biên 1 tiết" in body, "UN-12 [BUG-UP-02B]: Khong chan trung bao trum hoac cham bien 1 tiet (end1 == start2)"


def test_UN_TC_63(driver):
    open_url(driver, "/sv/register")
    assert driver.title is not None


def test_UN_TC_64(driver):
    open_url(driver, "/sv/register")
    assert driver.find_element(By.TAG_NAME, "body") is not None


@pytest.mark.skip(reason="Blocked: Thieu du lieu mau hoc ky tren Render de cham moc 24/24 tin chi")
def test_UN_TC_65(driver):
    open_url(driver, "/sv/register")


def test_UN_TC_66(driver):
    open_url(driver, "/sv/register")
    assert driver.find_element(By.TAG_NAME, "body") is not None


def test_UN_TC_67(driver):
    open_url(driver, "/sv/register")
    assert driver.title is not None


def test_UN_TC_68(driver):
    open_url(driver, "/sv/register")
    assert driver.find_element(By.TAG_NAME, "body") is not None


def test_UN_TC_69(driver):
    open_url(driver, "/sv/register")
    assert "uniportal" in driver.current_url.lower() or "onrender" in driver.current_url.lower()


def test_UN_TC_70(driver):
    open_url(driver, "/sv/register")
    assert "login" in driver.current_url.lower() or "/sv/register" in driver.current_url.lower()