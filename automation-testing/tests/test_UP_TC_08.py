import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_08(unittest.TestCase):
    """UP-TC-08: Chuyển hướng về /login khi chưa đăng nhập truy cập trang nội bộ"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_08(self):
        driver, wait = self.driver, self.wait
        driver.get(f"{BASE_URL}/logout")
        driver.get(f"{BASE_URL}/student/home")
        assert "/login" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
