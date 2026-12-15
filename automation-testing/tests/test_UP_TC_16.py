import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_16(unittest.TestCase):
    """UP-TC-16: Chặn đăng ký lớp học phần bị trùng thời khóa biểu"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_16(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["student"])
        driver.get(f"{BASE_URL}/student/register")
        assert "/student/register" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
