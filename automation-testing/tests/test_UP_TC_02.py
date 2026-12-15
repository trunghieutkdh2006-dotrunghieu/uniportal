import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_02(unittest.TestCase):
    """UP-TC-02: Đăng nhập thành công với Giảng viên GV001 và Admin"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_02(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["lecturer"])
        assert "/login" not in driver.current_url and "error" not in driver.current_url
        login(driver, wait, *CREDS["admin"])
        assert "/login" not in driver.current_url and "error" not in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
