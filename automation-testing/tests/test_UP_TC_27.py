import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_27(unittest.TestCase):
    """UP-TC-27: Quản trị viên mở lớp học phần mới (/admin/sections)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_27(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["admin"])
        driver.get(f"{BASE_URL}/admin/sections")
        assert "/admin/sections" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
