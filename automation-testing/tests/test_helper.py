import time
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.chrome.service import Service
from selenium.webdriver.chrome.options import Options
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC
from webdriver_manager.chrome import ChromeDriverManager

BASE_URL = "https://uniportal-sg.onrender.com"
CREDS = {
    "admin": ("admin", "123456"),
    "student": ("A51294", "123456"),
    "lecturer": ("GV001", "123456"),
}

def create_driver():
    options = Options()
    options.add_argument("--window-size=1440,900")
    options.add_argument("--guest")
    options.add_argument("--disable-features=PasswordLeakDetection")
    prefs = {
        "credentials_enable_service": False,
        "profile.password_manager_enabled": False,
        "profile.password_manager_leak_detection": False,
    }
    options.add_experimental_option("prefs", prefs)
    driver = webdriver.Chrome(service=Service(ChromeDriverManager().install()), options=options)
    wait = WebDriverWait(driver, 45)
    return driver, wait

def login(driver, wait, username, password):
    driver.get(f"{BASE_URL}/logout")
    driver.get(f"{BASE_URL}/login")
    user_input = wait.until(EC.presence_of_element_located((By.NAME, "username")))
    pass_input = driver.find_element(By.NAME, "password")
    user_input.clear()
    user_input.send_keys(username)
    pass_input.clear()
    pass_input.send_keys(password)
    time.sleep(0.5)
    driver.find_element(By.CSS_SELECTOR, "button[type='submit']").click()
    wait.until(lambda d: "/login" not in d.current_url or "error" in d.current_url)
    time.sleep(1.5)
    if "error" in driver.current_url:
        raise AssertionError(f"Đăng nhập thất bại với {username}, URL: {driver.current_url}")
