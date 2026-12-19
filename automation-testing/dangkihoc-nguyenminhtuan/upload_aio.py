import os
import subprocess
import sys
import requests

AIO_BASE_URL = os.getenv("AIO_BASE_URL", "https://tcms.aiojiraapps.com/aio-tcms/api/v1")
JIRA_PROJECT_KEY = os.getenv("JIRA_PROJECT_KEY", "UN")
CYCLE_KEY = os.getenv("AIO_CYCLE_KEY", "UN-CY-11")
AIO_TOKEN = os.getenv("AIO_API_TOKEN", "")
TEST_FILE = os.getenv("TEST_FILE", "test_dangkihoc_aio.py")
XML_FILE = os.getenv("JUNIT_XML_PATH", "junit_results.xml")


def main():
    cmd = [sys.executable, "-m", "pytest", TEST_FILE, "--tb=short", f"--junitxml={XML_FILE}"]
    run_res = subprocess.run(cmd)
    print("Pytest exit code:", run_res.returncode)

    if not AIO_TOKEN:
        print("Chua co AIO_API_TOKEN, da xuat file:", XML_FILE)
        return

    url = f"{AIO_BASE_URL}/project/{JIRA_PROJECT_KEY}/testcycle/{CYCLE_KEY}/import/results"
    headers = {
        "accept": "application/json;charset=utf-8",
        "Authorization": f"AioAuth {AIO_TOKEN}",
    }
    params = {"type": "Junit"}
    data = {
        "createNewRun": "true",
        "addCaseToCycle": "true",
        "createCase": "false",
    }

    with open(XML_FILE, "rb") as f:
        files = {"file": (XML_FILE, f, "text/xml")}
        print(f"Dang day ket qua len Cycle {CYCLE_KEY}...")
        response = requests.post(url, headers=headers, params=params, data=data, files=files, timeout=30)

    print("Status Code:", response.status_code)
    print("Response:", response.text)


if __name__ == "__main__":
    main()