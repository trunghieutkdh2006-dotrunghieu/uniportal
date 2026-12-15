import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_06(unittest.TestCase):
    """UP-TC-06: Khôi phục mật khẩu qua email xác thực (/forgot)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_06(self):
        driver, wait = self.driver, self.wait
        raise unittest.SkipTest("Môi trường Render staging chưa cấu hình SMTP Mail Server")

if __name__ == "__main__":
    unittest.main(verbosity=2)
