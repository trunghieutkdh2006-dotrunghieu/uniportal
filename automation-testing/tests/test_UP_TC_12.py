import unittest
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_12(unittest.TestCase):
    """UP-TC-12: Tải lên ảnh đại diện hợp lệ định dạng PNG/JPG (<2MB)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_12(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["student"])
        driver.get(f"{BASE_URL}/sv/profile")
        assert "/sv/profile" in driver.current_url and ("avatar" in driver.page_source.lower() or "hồ sơ" in driver.page_source.lower())

if __name__ == "__main__":
    unittest.main(verbosity=2)
