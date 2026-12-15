import os
import sys
import subprocess
import requests

AIO_API_TOKEN = os.getenv("AIO_API_TOKEN", "").strip()
PROJECT_KEY = "UN"
CYCLE_KEY = "UN-CY-4"
XML_FILE = "junit_results.xml"

if not AIO_API_TOKEN:
    raise RuntimeError("Thiếu AIO_API_TOKEN. Hãy đặt biến môi trường AIO_API_TOKEN trước khi chạy.")

print("Đang chạy 20 test case Admin (UN-TC-91 -> UN-TC-110)...")
run_res = subprocess.run(
    [sys.executable, "-m", "pytest", "test_admin_aio.py", f"--junitxml={XML_FILE}"],
    check=False,
)

url = (
    f"https://tcms-prod-us.aiojiraapps.com/aio-tcms/api/v1/"
    f"project/{PROJECT_KEY}/testcycle/{CYCLE_KEY}/import/results"
)

headers = {
    "accept": "application/json;charset=utf-8",
    "Authorization": f"AioAuth {AIO_API_TOKEN}",
}

params = {
    "type": "Junit",
}

data = {
    "createNewRun": "true",
    "addCaseToCycle": "true",
    "createCase": "false",
}

with open(XML_FILE, "rb") as f:
    files = {"file": (XML_FILE, f, "text/xml")}
    print(f"Đang đẩy kết quả lên Cycle {CYCLE_KEY}...")
    response = requests.post(
        url, headers=headers, params=params, data=data, files=files, timeout=30
    )

print("Pytest exit code:", run_res.returncode)
print("Status Code:", response.status_code)
print("Response:", response.text)