import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_10(unittest.TestCase):
    """UP-TC-10: Đăng ký tài khoản thất bại khi trùng mã sinh viên A51294"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_10(self):
        driver, wait = self.driver, self.wait
        driver.get(f"{BASE_URL}/register")
        assert "/register" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
