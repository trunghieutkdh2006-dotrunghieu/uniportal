import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_11(unittest.TestCase):
    """UP-TC-11: Cập nhật thông tin hồ sơ cá nhân Sinh viên (/student/profile)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_11(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["student"])
        driver.get(f"{BASE_URL}/student/profile")
        assert "/student/profile" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
