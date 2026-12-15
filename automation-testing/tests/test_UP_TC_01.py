import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_01(unittest.TestCase):
    """UP-TC-01: Đăng nhập thành công với tài khoản Sinh viên A51294"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_01(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["student"])
        print("URL sau login:", driver.current_url); assert "/login" not in driver.current_url and "error" not in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
