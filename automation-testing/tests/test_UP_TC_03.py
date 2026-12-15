import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_03(unittest.TestCase):
    """UP-TC-03: Chặn truy cập trái phép của Sinh viên vào /admin/dashboard"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_03(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["student"])
        driver.get(f"{BASE_URL}/admin/dashboard")
        assert "/admin/dashboard" not in driver.current_url or "403" in driver.page_source

if __name__ == "__main__":
    unittest.main(verbosity=2)
