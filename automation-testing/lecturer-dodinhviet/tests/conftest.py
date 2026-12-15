import json
import os
from pathlib import Path

import pytest

from portal_http import TestPortal


@pytest.fixture(scope="session")
def portal():
    base_url = os.environ.get("UNIPORTAL_TEST_URL")
    if not base_url:
        pytest.skip("Dùng python automation-testing/lecturer-dodinhviet/run_local.py để tạo dữ liệu H2 thử nghiệm.")
    seed_file = Path(__file__).resolve().parents[3] / "website" / "src" / "main" / "resources" / "seed-data.json"
    instance = TestPortal(base_url, json.loads(seed_file.read_text(encoding="utf-8")))
    yield instance
    instance.gv.close()
    instance.sv.close()
