import requests

PROJECT_KEY = "UN"
CYCLE_KEY = "UN-CY-12"
API_TOKEN = "YTAzMTJiZTItODIyOC00NGZjLWI4MTQtZmQ0OGE5ZDhmNjA0LjdkMWNlOTQ1LWMwZGUtNDkwZi05MGZmLTc2ZmU5ODI2NWMyNA=="

# Tách chuỗi để trình duyệt không tự ẩn tên miền con
sub = "tcms"
domain = "aiojiraapps.com"
url = f"https://{sub}.{domain}/aio-tcms/api/v1/project/{PROJECT_KEY}/testcycle/{CYCLE_KEY}/import/results?type=JUnit"

headers = {
    "Authorization": f"AioAuth {API_TOKEN}",
    "accept": "application/json;charset=utf-8"
}

with open("junit_results_aio_ready.xml", "rb") as f:
    files = {"file": ("junit_results_aio_ready.xml", f, "text/xml")}
    data = {
        "createNewRun": "false",
        "addCaseToCycle": "false",
        "createCase": "false",
        "bddForceUpdateCase": "false"
    }
    response = requests.post(url, headers=headers, files=files, data=data)

print("Status Code:", response.status_code)
print("Response:", response.text)
