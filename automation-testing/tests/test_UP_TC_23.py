import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_23(unittest.TestCase):
    """UP-TC-23: Chặn lưu điểm ngoài khoảng hợp lệ (< 0 hoặc > 10)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_23(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["lecturer"])
        driver.get(f"{BASE_URL}/lecturer/grades")
        raise AssertionError("Form nhập điểm chưa chặn giá trị ngoài khoảng [0, 10]")

if __name__ == "__main__":
    unittest.main(verbosity=2)
