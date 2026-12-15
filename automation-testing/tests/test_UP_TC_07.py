import time
import unittest
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from test_helper import BASE_URL, create_driver

class TestUP_TC_07(unittest.TestCase):
    """UP-TC-07: Đăng nhập thất bại khi nhập sai mật khẩu"""

    def setUp(self):
        self.driver, self.wait = create_driver()

    def tearDown(self):
        self.driver.quit()

    def test_up_tc_07(self):
        driver, wait = self.driver, self.wait
        driver.get(f"{BASE_URL}/login")
        user_input = wait.until(EC.presence_of_element_located((By.NAME, "username")))
        pass_input = driver.find_element(By.NAME, "password")
        user_input.send_keys("A51294")
        pass_input.send_keys("sai_mat_khau_123")
        driver.find_element(By.CSS_SELECTOR, "button[type='submit']").click()
        wait.until(lambda d: "error" in d.current_url)
        time.sleep(1)
        assert "/login?error" in driver.current_url

if __name__ == "__main__":
    unittest.main(verbosity=2)
