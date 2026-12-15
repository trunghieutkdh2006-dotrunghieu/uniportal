import os
import unittest
import pandas as pd

INPUT_CSV = "AIO_Test_UniPortal_30TC-v2.csv"
OUTPUT_CSV = "AIO_Test_UniPortal_Executed.csv"

if __name__ == "__main__":
    loader = unittest.TestLoader()
    suite = loader.discover(start_dir=".", pattern="test_UP_TC_*.py")
    results_map = {}

    class CustomResult(unittest.TextTestResult):
        def _tc_id(self, test):
            name = test._testMethodName  # test_up_tc_01
            return name.replace("test_", "").upper().replace("_", "-")

        def addSuccess(self, test):
            super().addSuccess(test)
            results_map[self._tc_id(test)] = "P"

        def addFailure(self, test, err):
            super().addFailure(test, err)
            results_map[self._tc_id(test)] = "F"

        def addError(self, test, err):
            super().addError(test, err)
            results_map[self._tc_id(test)] = "F"

        def addSkip(self, test, reason):
            super().addSkip(test, reason)
            results_map[self._tc_id(test)] = "B"

    runner = unittest.TextTestRunner(verbosity=2, resultclass=CustomResult)
    runner.run(suite)

    if os.path.exists(INPUT_CSV):
        df = pd.read_csv(INPUT_CSV, encoding="utf-8-sig")
        df["Status"] = df["Test Id"].map(results_map).fillna(df["Status"])
        df.to_csv(OUTPUT_CSV, index=False, encoding="utf-8-sig")
        print(f"Đã xuất kết quả ra {OUTPUT_CSV}:")
        print(df["Status"].value_counts())
