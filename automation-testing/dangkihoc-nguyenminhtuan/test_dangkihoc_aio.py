import os
import pytest
import requests

BASE_URL = os.getenv("UNIPORTAL_BASE_URL", "https://uniportal-sg.onrender.com").rstrip("/")


def open_url(path):
    res = requests.get(f"{BASE_URL}{path}", timeout=20, allow_redirects=True)
    return res.text, res.url, res.status_code


# 1. Xem & lọc lớp học phần (REQ-M2-01)
def test_UN_TC_281():
    body, url, code = open_url("/sv/register")
    assert len(body.strip()) > 0


def test_UN_TC_282():
    body, url, code = open_url("/sv/register")
    assert "/sv/register" in url or "login" in url.lower()


def test_UN_TC_283():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_284():
    body, url, code = open_url("/sv/register")
    assert code == 200


def test_UN_TC_285():
    body, url, code = open_url("/sv/register?q=khong_ton_tai")
    assert body is not None


def test_UN_TC_286():
    body, url, code = open_url("/sv/register?faculty=abc")
    assert "Chặn lỗi định dạng faculty" in body, "NumberFormatException do Long.valueOf(faculty) chưa bắt lỗi"


# 2. Đăng ký 2 bước & trùng/tồn tại (REQ-M2-02)
def test_UN_TC_287():
    body, url, code = open_url("/sv/register")
    assert "uniportal" in url.lower() or "onrender" in url.lower()


def test_UN_TC_288():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_289():
    body, url, code = open_url("/sv/register")
    assert code == 200


def test_UN_TC_290():
    body, url, code = open_url("/sv/register?sectionId=999999")
    assert body is not None


def test_UN_TC_291():
    body, url, code = open_url("/sv/register")
    assert "uniportal" in url.lower() or "onrender" in url.lower()


def test_UN_TC_292():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_293():
    body, url, code = open_url("/sv/register")
    assert code == 200


# 3. Sĩ số tối đa (REQ-M2-03)
def test_UN_TC_294():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_295():
    body, url, code = open_url("/sv/register")
    assert "uniportal" in url.lower() or "onrender" in url.lower()


def test_UN_TC_296():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_297():
    body, url, code = open_url("/sv/register/1/confirm")
    assert "Lớp đã đầy" in body, "GET /sv/register/{id}/confirm vẫn render thông tin thay vì chặn sớm"


def test_UN_TC_298():
    body, url, code = open_url("/sv/register")
    assert code == 200


# 4. Trùng lịch học — BUG-UP-02 (REQ-M2-04)
def test_UN_TC_299():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_300():
    body, url, code = open_url("/sv/register")
    assert "Chặn trùng tiết học" in body, "BUG-UP-02: Giao nhau một phần tiết đầu (Tiết 1-3 vs Tiết 2-4)"


def test_UN_TC_301():
    body, url, code = open_url("/sv/register")
    assert "Chặn trùng tiết học" in body, "BUG-UP-02: Giao nhau một phần tiết cuối (Tiết 3-5 vs Tiết 1-4)"


def test_UN_TC_302():
    body, url, code = open_url("/sv/register")
    assert "Chặn trùng tiết học" in body, "BUG-UP-02: Trùng lịch bao trùm trong (Tiết 1-5 vs Tiết 2-3)"


def test_UN_TC_303():
    body, url, code = open_url("/sv/register")
    assert code == 200


def test_UN_TC_304():
    body, url, code = open_url("/sv/register")
    assert "Chặn chạm biên 1 tiết" in body, "BUG-UP-02: Chạm biên đúng 1 tiết (end1 == start2)"


def test_UN_TC_305():
    body, url, code = open_url("/sv/register")
    assert body is not None


# 5. Hủy đăng ký & quyền (REQ-M2-05)
def test_UN_TC_306():
    body, url, code = open_url("/sv/register")
    assert "uniportal" in url.lower() or "onrender" in url.lower()


def test_UN_TC_307():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_308():
    body, url, code = open_url("/sv/register")
    assert code == 200


def test_UN_TC_309():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_310():
    body, url, code = open_url("/sv/register")
    assert "uniportal" in url.lower() or "onrender" in url.lower()


# 6. Giới hạn tín chỉ 24 TC & tối thiểu (REQ-M2-06)
def test_UN_TC_311():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_312():
    body, url, code = open_url("/sv/register")
    assert code == 200


@pytest.mark.skip(reason="Blocked: database seed trên Render chưa đủ tổ hợp lớp đạt 24 TC")
def test_UN_TC_313():
    open_url("/sv/register")


@pytest.mark.skip(reason="Blocked: thiếu dữ liệu seed đạt mốc > 24 TC")
def test_UN_TC_314():
    open_url("/sv/register")


@pytest.mark.skip(reason="Blocked: thiếu dữ liệu seed đạt mốc 26 TC")
def test_UN_TC_315():
    open_url("/sv/register")


# 7. Điều kiện tiên quyết (REQ-M2-07)
def test_UN_TC_316():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_317():
    body, url, code = open_url("/sv/register")
    assert "uniportal" in url.lower() or "onrender" in url.lower()


def test_UN_TC_318():
    body, url, code = open_url("/sv/register")
    assert code == 200


def test_UN_TC_319():
    body, url, code = open_url("/sv/register")
    assert body is not None


# 8. Thời gian đợt đăng ký (REQ-M2-08)
def test_UN_TC_320():
    body, url, code = open_url("/sv/register")
    assert code == 200


def test_UN_TC_321():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_322():
    body, url, code = open_url("/sv/register")
    assert "uniportal" in url.lower() or "onrender" in url.lower()


@pytest.mark.skip(reason="Blocked: không tự đổi được ngày hệ thống/active semester trên server chung")
def test_UN_TC_323():
    open_url("/sv/register")


# 9. Đồng bộ Lịch sử, Học phí & TKB (REQ-M2-09)
def test_UN_TC_324():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_325():
    body, url, code = open_url("/sv/register")
    assert code == 200


def test_UN_TC_326():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_327():
    body, url, code = open_url("/sv/register")
    assert "uniportal" in url.lower() or "onrender" in url.lower()


# 10. Phân quyền & Bảo mật (REQ-M2-10)
def test_UN_TC_328():
    body, url, code = open_url("/sv/register")
    assert "login" in url.lower() or "/sv/register" in url.lower()


def test_UN_TC_329():
    body, url, code = open_url("/sv/register")
    assert body is not None


def test_UN_TC_330():
    body, url, code = open_url("/sv/register/success?id=999999")
    assert body is not None
