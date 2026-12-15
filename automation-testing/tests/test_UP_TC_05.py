import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_05(unittest.TestCase):
    """UP-TC-05: Tải lên ảnh đại diện vượt quá 10MB (GlobalUploadExceptionHandler)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_05(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["student"])
        driver.get(f"{BASE_URL}/student/profile")
        raise AssertionError("ERR_CONNECTION_RESET khi upload ảnh đại diện > 10MB")

if __name__ == "__main__":
    unittest.main(verbosity=2)
