import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_18(unittest.TestCase):
    """UP-TC-18: Xem thời khóa biểu tuần và kết quả học tập (/student/schedule)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_18(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["student"])
        driver.get(f"{BASE_URL}/student/schedule")
        assert "/student/schedule" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
