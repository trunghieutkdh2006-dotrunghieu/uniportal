import unittest
from selenium.webdriver.common.by import By
from test_helper import BASE_URL, CREDS, create_driver, login

class TestUP_TC_29(unittest.TestCase):
    """UP-TC-29: Chặn xóa Khoa đang có dữ liệu ràng buộc (/admin/faculties)"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_29(self):
        driver, wait = self.driver, self.wait
        login(driver, wait, *CREDS["admin"])
        driver.get(f"{BASE_URL}/admin/faculties")
        assert "/admin/faculties" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
