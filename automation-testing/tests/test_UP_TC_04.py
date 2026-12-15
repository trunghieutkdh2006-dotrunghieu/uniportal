import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_04(unittest.TestCase):
    """UP-TC-04: Đăng ký tài khoản sinh viên mới (/register)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_04(self):
        driver, wait = self.driver, self.wait
        driver.get(f"{BASE_URL}/register")
        assert driver.find_element(By.TAG_NAME, "form") is not None

if __name__ == "__main__":
    unittest.main(verbosity=2)
