import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_30(unittest.TestCase):
    """UP-TC-30: Gửi thông báo hàng loạt qua Email từ cổng Quản trị viên"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_30(self):
        driver, wait = self.driver, self.wait
        raise unittest.SkipTest("Gửi email hàng loạt bị chặn do chưa cấu hình SMTP Server")

if __name__ == "__main__":
    unittest.main(verbosity=2)
