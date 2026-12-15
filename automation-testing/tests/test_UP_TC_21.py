import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_21(unittest.TestCase):
    """UP-TC-21: Giảng viên GV001 xem lịch giảng dạy cá nhân (/lecturer/schedule)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_21(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["lecturer"])
        driver.get(f"{BASE_URL}/lecturer/schedule")
        assert "/lecturer/schedule" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
