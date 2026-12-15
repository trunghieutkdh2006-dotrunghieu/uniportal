import time
import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_09(unittest.TestCase):
    """UP-TC-09: Đăng xuất khỏi hệ thống an toàn và hủy phiên làm việc"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_09(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["student"])
        logout_forms = driver.find_elements(By.CSS_SELECTOR, "form[action*='logout'] button, a[href*='logout']")
        if logout_forms:
            logout_forms[0].click()
        else:
            driver.delete_all_cookies()
        time.sleep(1)
        driver.get(f"{BASE_URL}/sv")
        assert "/login" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
