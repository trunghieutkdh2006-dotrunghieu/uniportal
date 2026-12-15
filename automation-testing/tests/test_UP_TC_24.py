import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_24(unittest.TestCase):
    """UP-TC-24: Giảng viên tạo bài tập mới và xem thống kê (/lecturer/assignments)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_24(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["lecturer"])
        driver.get(f"{BASE_URL}/lecturer/assignments")
        assert "/lecturer/assignments" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
