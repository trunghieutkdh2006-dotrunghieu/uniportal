# -*- coding: utf-8 -*-
"""
Automation test (Selenium) - Member 3: Thời khóa biểu, Lớp học phần, Kết quả học tập, Thông báo (Cổng sinh viên /sv).
Website : https://uniportal-sg.onrender.com        Tài khoản dùng để test: SV002

Chạy:
    python test_member3_student_portal.py                 # mở trình duyệt thật
    python test_member3_student_portal.py --headless      # chạy ẩn
    python test_member3_student_portal.py --only 8 9      # chỉ chạy case thứ 8, 9 (số thứ tự 1..50)
    python test_member3_student_portal.py --key-start 21  # đánh số UP-TC-21 ... UP-TC-70 (mặc định)

Kết quả:
    Ảnh Fail/Blocked được khoanh đỏ vùng lỗi + banner đỏ ghi lý do ngay trên ảnh; ảnh Pass giữ nguyên.
    screenshots/member3/<key>_<pass|fail|blocked>.png
    debug/                        (nội dung trang của các case Fail/Blocked + danh sách link menu: nav_links.txt)
    Jira_TestCases_Member3_Student_Schedule_Grades.csv   (50 dòng, 18 cột)
"""
import argparse
import csv
import os
import re
import sys
import tempfile
import time
from datetime import datetime
from urllib.parse import urlparse

from selenium import webdriver
from selenium.common.exceptions import TimeoutException
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait

# --------------------------------------------------------------------------------------
# CẤU HÌNH (ghi đè bằng biến môi trường để không phải commit mật khẩu lên GitHub)
# --------------------------------------------------------------------------------------
BASE_URL = os.getenv("BASE_URL", "https://uniportal-sg.onrender.com")
SV = (os.getenv("SV_DATA_USER", "SV002"), os.getenv("SV_DATA_PASS", "123456"))   # chỉ test trên SV002

CSV_NAME = "Jira_TestCases_Member3_Student_Schedule_Grades.csv"
CSV_HEADER = ["Test Key", "Title", "Preconditions", "Priority", "Test Steps", "Data for Steps",
              "Expected Results", "Actual Results", "Execution Status", "Bug Report / Jira Issue",
              "Evidence / Screenshot", "Jira Story ID", "Test Type", "Component", "Release",
              "Test Case Status", "", "Creator"]          # đúng 18 cột như file mẫu (cột 17 để trống)
STORY_ID, RELEASE, CREATOR = "UP-5", "v1.0", "Member 3"

VALID_LETTERS = {"A+", "A", "B+", "B", "C+", "C", "D+", "D", "F"}
SERVERERR_RE = re.compile(r"internal server error|status=500|http status 500|unhandled exception|stack ?trace|"
                          r"traceback|nullpointer|\b\w+Exception:|something went wrong|application error", re.I)
NOTFOUND_RE = re.compile(r"whitelabel|type=not found|status=404|http status 404|404\s*[-–:]?\s*(not found|không tìm thấy)|"
                         r"không tìm thấy trang|trang không tồn tại", re.I)
DATAERR_RE = re.compile(r"\bNaN\b|\bundefined\b", re.I)
EMPTY_RE = re.compile(r"chưa có|không có|trống|chưa đăng ký|chưa được|bạn chưa|no data|empty", re.I)
DENIED_RE = re.compile(r"403|forbidden|không có quyền|access denied|unauthorized|không được phép|từ chối", re.I)

# Quy tắc tự dò menu sinh viên: (khóa, regex trên href, regex trên chữ hiển thị)
NAV_RULES = [
    ("schedule", r"schedule", r"thời khóa biểu|thời khoá biểu"),
    ("history", r"history", r"lịch sử"),
    ("notifications", r"notif|thong-?bao", r"thông báo"),
    ("grades", r"grade|result|score|transcript|mark", r"kết quả|bảng điểm|điểm"),
    ("register", r"register", r"đăng ký học phần"),
    ("courses", r"course|section|class", r"danh sách học phần|khóa học|lớp học"),
]
NAV_LABEL = {"schedule": "Thời khóa biểu", "history": "Lịch sử đăng ký", "notifications": "Thông báo",
             "grades": "Kết quả học tập", "register": "Đăng ký học phần", "courses": "Danh sách học phần"}
NAV_DEFAULT = {"schedule": "/sv/schedule", "history": "/sv/history", "register": "/sv/register", "courses": "/sv/courses"}
NAV_GUESSES = {"grades": ["/sv/grades", "/sv/results", "/sv/transcript", "/sv/scores", "/sv/marks"],
               "notifications": ["/sv/notifications", "/sv/notification", "/sv/thong-bao"]}


class TestFail(Exception):
    """Kết quả thực tế khác kỳ vọng -> Fail (nên tạo Bug)."""


class TestBlocked(Exception):
    """Không thể thực hiện test (thiếu chức năng / thiếu dữ liệu / URL sai / lỗi môi trường) -> Blocked."""


def expect(cond, msg):
    if not cond:
        raise TestFail(msg)


def snippet(text, m, before=80, after=120):
    return " ".join(text[max(0, m.start() - before): m.end() + after].split())


# --------------------------------------------------------------------------------------
# Khai báo test case (metadata -> CSV). num = số thứ tự 1..20, key = UP-TC-<key_start + num - 1>
# --------------------------------------------------------------------------------------
TESTS = []


def tc(num, title, pre, priority, steps, data, expected, component="Student Portal", ttype="Functional"):
    def deco(fn):
        TESTS.append(dict(num=num, key="", title=title, pre=pre, priority=priority,
                          steps="\n".join(f"{i}. {s}" for i, s in enumerate(steps, 1)),
                          data=data, expected=expected, component=component, ttype=ttype, fn=fn))
        return fn
    return deco


# --------------------------------------------------------------------------------------
# Ngữ cảnh chạy test + các hàm tiện ích
# --------------------------------------------------------------------------------------
class Ctx:
    def __init__(self, driver, base, out_dir, download_dir):
        self.d, self.base = driver, base.rstrip("/")
        self.out_dir, self.download_dir = out_dir, download_dir
        self.shot_dir = os.path.join(out_dir, "screenshots", "member3")
        self.debug_dir = os.path.join(out_dir, "debug")
        self.nav, self.nav_found, self.nav_all, self.notif_hint = {}, set(), [], False
        self.sv_user = SV[0]

    # ---- trang ----
    def text(self):
        return self.d.find_element(By.TAG_NAME, "body").text

    def settle(self, timeout=15):
        WebDriverWait(self.d, timeout).until(lambda x: x.execute_script("return document.readyState") == "complete")
        end, last = time.time() + 6, -1            # chờ nội dung ổn định
        while time.time() < end:
            n = len(self.text())
            if n > 30 and n == last:
                break
            last = n
            time.sleep(0.8)

    def check_page(self, path, allow_login=False, allow_error=False):
        t, url = self.text(), self.d.current_url
        if not allow_login and "/login" in url and not path.startswith("/login"):
            raise TestBlocked(f"Bị chuyển về trang đăng nhập khi mở {path} (phiên đăng nhập bị mất)")
        if not allow_error:
            m = SERVERERR_RE.search(t)
            if m:
                raise TestFail(f"Trang {path} báo lỗi máy chủ: '...{snippet(t, m)}...'")
            if NOTFOUND_RE.search(t):
                raise TestBlocked(f"Đường dẫn {path} không tồn tại (404) - cần cập nhật URL cho đúng hệ thống")

    def go(self, path, allow_login=False, allow_error=False):
        self.d.get(self.base + path)
        self.settle()
        self.check_page(path, allow_login, allow_error)

    def no_error(self, text=None):
        t = text if text is not None else self.text()
        for rx in (SERVERERR_RE, DATAERR_RE):
            m = rx.search(t)
            if m:
                raise TestFail(f"Trang hiển thị lỗi/dữ liệu bất thường: '...{snippet(t, m)}...' (URL: {self.d.current_url})")

    def page(self, key):
        p = self.nav.get(key)
        if not p:
            raise TestBlocked(f"Không tìm thấy mục '{NAV_LABEL[key]}' trong menu sinh viên (xem debug/nav_links.txt) "
                              f"- chức năng có thể chưa có hoặc URL khác")
        return p

    # ---- phiên đăng nhập ----
    def fresh(self):
        """Xóa phiên cũ để mỗi test độc lập."""
        self.d.get(self.base + "/login")
        self.d.delete_all_cookies()
        try:
            self.d.execute_script("window.localStorage.clear();window.sessionStorage.clear();")
        except Exception:
            pass
        self.d.get(self.base + "/login")
        self.settle()

    def _first_displayed(self, selectors):
        for sel in selectors:
            for el in self.d.find_elements(By.CSS_SELECTOR, sel):
                if el.is_displayed():
                    return el
        return None

    def login_form(self):
        user = self._first_displayed(["input[name='username']", "input#username", "input[type='text']",
                                      "input:not([type])", "input[type='email']"])
        pwd = self._first_displayed(["input[type='password']"])
        return user, pwd

    def submit_login(self):
        els = self.d.find_elements(By.XPATH, "//button[contains(normalize-space(.),'Đăng nhập')]")
        btn = next((e for e in els if e.is_displayed()), None) or \
            self._first_displayed(["button[type='submit']", "input[type='submit']"])
        expect(btn is not None, "Không tìm thấy nút 'Đăng nhập'")
        btn.click()

    def login(self, user, password):
        """True nếu đăng nhập thành công (rời khỏi /login), False nếu bị từ chối (/login?error)."""
        for _ in range(2):                          # thử lại 1 lần nếu trang chưa sẵn sàng (Render khởi động chậm)
            if "/login" not in self.d.current_url:
                self.d.get(self.base + "/login")
                self.settle()
            time.sleep(1.5)
            u, p = self.login_form()
            expect(u is not None and p is not None, "Không tìm thấy ô nhập tài khoản/mật khẩu trên trang đăng nhập")
            u.clear(); u.send_keys(user)
            p.clear(); p.send_keys(password)
            self.submit_login()
            try:
                WebDriverWait(self.d, 40).until(lambda x: "/login" not in x.current_url or "error" in x.current_url)
            except TimeoutException:
                self.d.get(self.base + "/login")
                self.settle()
                continue
            if "error" in self.d.current_url:
                return False
            self.settle()
            return True
        return False

    def login_sv(self):
        if not self.login(*SV):
            raise TestBlocked(f"Không đăng nhập được bằng tài khoản {SV[0]}")

    def logout(self):
        """Bấm 'Đăng xuất' (xử lý cả trang xác nhận mặc định của Spring Security). False nếu không thấy nút."""
        el = None
        for xp in ["//form[contains(@action,'logout')]//button", "//form[contains(@action,'logout')]//input[@type='submit']",
                   "//a[contains(@href,'logout')]"]:
            found = self.d.find_elements(By.XPATH, xp)
            if found:
                el = found[0]
                break
        if el is None:
            for v in ["Đăng xuất", "Logout", "Log out"]:
                found = self.d.find_elements(By.XPATH, f"//*[self::a or self::button][contains(normalize-space(.),'{v}')]")
                if found:
                    el = found[0]
                    break
        if el is None:
            return False
        self.d.execute_script("arguments[0].click();", el)    # JS click: nút có thể nằm trong menu bị thu gọn
        time.sleep(1.5)
        try:
            self.d.switch_to.alert.accept()
        except Exception:
            pass
        if "/login" not in self.d.current_url:               # trang xác nhận "Are you sure you want to log out?"
            btns = [b for b in self.d.find_elements(By.XPATH, "//button | //input[@type='submit']")
                    if b.is_displayed() and re.search(r"log ?out|đăng xuất|xác nhận|đồng ý", (b.text or b.get_attribute("value") or ""), re.I)]
            if btns and re.search(r"log ?out|đăng xuất", self.text(), re.I):
                btns[0].click()
        try:
            WebDriverWait(self.d, 15).until(lambda x: "/login" in x.current_url)
        except TimeoutException:
            pass
        return True

    # ---- dò menu sinh viên ----
    def scan_nav(self):
        """Đăng nhập, đọc các link menu ở trang chủ sinh viên, gán vào self.nav."""
        self.nav, self.nav_found, self.nav_all = {}, set(), []
        self.login_sv()
        links = []
        for a in self.d.find_elements(By.TAG_NAME, "a"):
            href = a.get_attribute("href") or ""
            txt = " ".join((a.get_attribute("textContent") or "").split())
            pu = urlparse(href)
            if pu.path.startswith("/sv") and "logout" not in pu.path.lower():
                links.append((txt, pu.path))
        self.notif_hint = bool(self.d.find_elements(
            By.XPATH, "//*[self::button or @role='button'][contains(.,'notifications') or contains(.,'Thông báo') "
                      "or contains(@aria-label,'hông báo')]"))
        for _, path in links:
            if path.rstrip("/") != "/sv" and path not in self.nav_all:
                self.nav_all.append(path)
        os.makedirs(self.debug_dir, exist_ok=True)
        with open(os.path.join(self.debug_dir, "nav_links.txt"), "w", encoding="utf-8") as f:
            f.write(f"Sau đăng nhập ({self.sv_user}) URL = {self.d.current_url}\n\nCác link /sv/... tìm thấy:\n")
            f.writelines(f"  {path:30} | {txt}\n" for txt, path in links)
        used = set()
        for key, href_rx, text_rx in NAV_RULES:
            for txt, path in links:
                if path in used or path.rstrip("/") == "/sv":
                    continue
                if re.search(href_rx, path, re.I) or re.search(text_rx, txt, re.I):
                    self.nav[key] = path
                    self.nav_found.add(key)
                    used.add(path)
                    break
        for key, path in NAV_DEFAULT.items():
            self.nav.setdefault(key, path)
        for key, paths in NAV_GUESSES.items():      # menu không có -> thử đoán URL phổ biến
            if key in self.nav:
                continue
            for path in paths:
                self.d.get(self.base + path)
                self.settle()
                t = self.text()
                if "/login" not in self.d.current_url and not NOTFOUND_RE.search(t) and not SERVERERR_RE.search(t):
                    self.nav[key] = path
                    break
        with open(os.path.join(self.debug_dir, "nav_links.txt"), "a", encoding="utf-8") as f:
            f.write("\nÁnh xạ dùng cho test:\n" + "".join(f"  {k:14} -> {v}\n" for k, v in self.nav.items()))
            f.write("Không tìm thấy: " + ", ".join(k for k in NAV_LABEL if k not in self.nav) + "\n")
            f.write(f"Có nút/biểu tượng 'Thông báo' (không phải link): {self.notif_hint}\n")

    # ---- bảng ----
    def tables(self):
        out = []
        for t in self.d.find_elements(By.TAG_NAME, "table"):
            if not t.is_displayed():
                continue
            headers = [h.text.strip() for h in t.find_elements(By.CSS_SELECTOR, "thead th, thead td")]
            rows = []
            for tr in t.find_elements(By.CSS_SELECTOR, "tbody tr"):
                cells = [c.text.strip() for c in tr.find_elements(By.CSS_SELECTOR, "td, th")]
                if cells:
                    rows.append(cells)
            if not headers and rows:
                headers = rows.pop(0)
            out.append((headers, rows))
        return out

    def data_rows(self):
        """Số dòng dữ liệu thật (bỏ dòng thông báo trống kiểu 'Bạn chưa có học phần nào.')."""
        return sum(1 for _, rows in self.tables() for r in rows if not is_empty_row(r))

    def headers_text(self):
        hs = [h for headers, _ in self.tables() for h in headers if h]
        return ", ".join(hs) if hs else "(không có bảng)"

    def grade_tables(self):
        res = []
        for headers, rows in self.tables():
            cols = grade_cols(headers)
            if "total" in cols or "letter" in cols:
                res.append((cols, rows))
        return res

    def grade_rows(self):
        """Trả về [(cols, rows_dữ_liệu_thật)]; Blocked nếu trang chưa có điểm hoặc không nhận diện được bảng."""
        tables = self.grade_tables()
        t = " ".join(self.text().split())
        if not tables:
            if EMPTY_RE.search(t):
                raise TestBlocked(f"Trang kết quả học tập của {self.sv_user} chưa có dữ liệu điểm (trang hiển thị: '{t[:120]}')")
            raise TestBlocked("Không nhận diện được bảng điểm (<table> có cột Điểm tổng kết/Điểm chữ). "
                              "Xem debug/ và chỉnh grade_cols() cho đúng giao diện thực tế.")
        out = [(cols, [r for r in rows if not is_empty_row(r)]) for cols, rows in tables]
        if not any(rows for _, rows in out):
            raise TestBlocked(f"Trang kết quả học tập của {self.sv_user} chưa có dữ liệu điểm nào để kiểm tra "
                              f"(trang hiển thị: '{t[:120]}') - cần giảng viên nhập điểm cho {self.sv_user} trước")
        return out

    # ---- chi tiết lớp học phần ----
    def open_course_detail(self):
        self.go(self.page("courses"))
        before = set(self.d.window_handles)
        links = [a for a in self.d.find_elements(By.XPATH, "//a[contains(@href,'/sv/courses/')]") if a.is_displayed()]
        if not links:
            links = [a for a in self.d.find_elements(By.XPATH, "//table//a[@href and not(contains(@href,'logout'))]") if a.is_displayed()]
        if not links:
            raise TestBlocked("Danh sách học phần không có liên kết xem chi tiết lớp học phần")
        links[0].click()
        time.sleep(1)
        new = [h for h in self.d.window_handles if h not in before]
        if new:
            self.d.switch_to.window(new[-1])
        self.settle()
        self.check_page(urlparse(self.d.current_url).path)
        t = self.text()
        self.no_error(t)
        return t

    # ---- bằng chứng ----
    ANNOTATE_JS = r"""
    var status = arguments[0], reason = arguments[1], tokens = arguments[2], rx = arguments[3];
    var RED = '#e00000';
    var old = document.getElementById('__qa_banner'); if (old) old.remove();
    var marked = 0;
    function mark(el) {
        if (!el || el.__qa) return; el.__qa = 1; marked++;
        el.style.setProperty('outline', '4px solid ' + RED, 'important');
        el.style.setProperty('outline-offset', '3px', 'important');
        el.style.setProperty('background-color', 'rgba(255,0,0,0.12)', 'important');
        el.style.setProperty('border-radius', '6px', 'important');
    }
    // 1) khoanh các phần tử chứa đoạn chữ trích trong lý do lỗi
    var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_ELEMENT);
    var all = []; while (walker.nextNode()) all.push(walker.currentNode);
    function smallestWith(re) {
        var best = [];
        all.forEach(function (el) {
            if (el.id === '__qa_banner' || ['SCRIPT','STYLE','HTML','BODY'].indexOf(el.tagName) >= 0) return;
            var t = (el.innerText || '').trim();
            if (!t || t.length > 600 || !re.test(t)) return;
            for (var i = 0; i < el.children.length; i++) {
                if (re.test((el.children[i].innerText || ''))) return;   // chỉ lấy phần tử nhỏ nhất
            }
            best.push(el);
        });
        return best.slice(0, 6);
    }
    try { smallestWith(new RegExp(rx, 'i')).forEach(mark); } catch (e) {}
    tokens.forEach(function (tk) {
        try { smallestWith(new RegExp(tk.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), 'i')).forEach(mark); } catch (e) {}
    });
    // 2) không tìm được chỗ cụ thể -> khoanh bảng/khu vực nội dung chính
    if (!marked) {
        var main = document.querySelector('table, main, .container, form') || document.body;
        mark(main);
    }
    // 3) viền đỏ quanh cả trang + banner ghi rõ lý do
    document.documentElement.style.setProperty('box-shadow', 'inset 0 0 0 8px ' + RED, 'important');
    var b = document.createElement('div'); b.id = '__qa_banner';
    b.style.cssText = 'position:fixed;left:0;right:0;bottom:0;z-index:2147483647;background:' + RED +
        ';color:#fff;font:bold 16px/1.4 Arial,sans-serif;padding:10px 16px;max-height:30vh;overflow:hidden;';
    b.textContent = (status === 'Fail' ? '\u274C FAILED: ' : '\u26D4 BLOCKED: ') + reason;
    document.body.appendChild(b);
    var first = document.querySelector('[style*="outline"]');
    if (first && first.scrollIntoView) first.scrollIntoView({block: 'center'});
    return marked;
    """

    def annotate(self, status, reason):
        """Fail/Blocked: khoanh đỏ vùng nghi lỗi + banner đỏ ghi lý do ngay trên ảnh chụp."""
        tokens = [x for x in re.findall(r"'([^']{3,60})'", reason or "") if not x.startswith("...")][:5]
        rx = SERVERERR_RE.pattern + "|" + NOTFOUND_RE.pattern + "|" + DATAERR_RE.pattern
        try:
            self.d.execute_script(self.ANNOTATE_JS, status, (reason or "")[:300], tokens, rx)
            time.sleep(0.4)
        except Exception:
            pass

    def screenshot(self, key, status, reason=""):
        os.makedirs(self.shot_dir, exist_ok=True)
        name = f"{key}_{status.lower()}.png"
        if status != "Pass":                        # lưu nội dung trang (trước khi chú thích) để chẩn đoán
            os.makedirs(self.debug_dir, exist_ok=True)
            with open(os.path.join(self.debug_dir, f"{key}_{status.lower()}.txt"), "w", encoding="utf-8") as f:
                f.write(f"URL: {self.d.current_url}\n\n===== TEXT =====\n{self.text()[:4000]}\n\n"
                        f"===== HTML (đầu trang) =====\n{self.d.page_source[:6000]}")
            self.annotate(status, reason)
        self.d.save_screenshot(os.path.join(self.shot_dir, name))
        return name


def grade_cols(headers):
    cols = {}
    for i, h in enumerate(headers):
        h = h.lower()
        if "chữ" in h or "xếp loại" in h:
            cols["letter"] = i
        elif re.search(r"tổng kết|hệ 10|hệ số 10|\btk\b", h):
            cols["total"] = i
        elif re.search(r"quá trình|\bqt\b|chuyên cần|\bcc\b|thường xuyên", h):
            cols["qt"] = i
        elif re.search(r"giữa kỳ|giữa kì|\bgk\b", h):
            cols["gk"] = i
        elif re.search(r"cuối kỳ|cuối kì|\bck\b|\bthi\b", h):
            cols["ck"] = i
        elif re.search(r"môn|học phần", h) and "name" not in cols:
            cols["name"] = i
    return cols


def num(s):
    try:
        return float(str(s).replace(",", ".").strip())
    except ValueError:
        return None


def is_placeholder(s):
    return s.strip().lower() in {"", "-", "–", "—", "null", "n/a", "chưa có điểm", "chưa có"} or "chưa" in s.lower()


def is_empty_row(r):
    """Dòng 'không có dữ liệu' (ví dụ 'Bạn chưa có học phần nào.') chứ không phải dòng dữ liệu thật."""
    joined = " ".join(r)
    return len(r) <= 1 or (bool(EMPTY_RE.search(joined)) and not any(num(x) is not None for x in r))


def cell(row, cols, k):
    i = cols.get(k)
    return row[i] if i is not None and i < len(row) else ""


# --------------------------------------------------------------------------------------
# 20 TEST CASE GỐC (tất cả dùng tài khoản SV002)
# --------------------------------------------------------------------------------------
@tc(1, "Xem thời khóa biểu cá nhân theo tuần/học kỳ", "Sinh viên đã đăng nhập và đã đăng ký ít nhất 1 lớp học phần.", "Medium",
    ["Truy cập menu 'Thời khóa biểu' (/sv/schedule).", "Kiểm tra thông tin hiển thị theo các thứ trong tuần."],
    "Tài khoản SV002 (có dữ liệu mẫu)", "Thời khóa biểu hiển thị theo các thứ trong tuần, không có lỗi hệ thống.")
def t01(c):
    c.login_sv()
    c.go(c.page("schedule"))
    t = c.text(); c.no_error(t)
    days = sorted({d.lower() for d in re.findall(
        r"Thứ\s*(?:[2-7]|Hai|Ba|Tư|Năm|Sáu|Bảy)|Chủ\s*nhật|Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday", t, re.I)})
    expect(days, "Trang thời khóa biểu không hiển thị các thứ trong tuần (Thứ 2 ... Chủ nhật)")
    return f"Thời khóa biểu hiển thị, tìm thấy các mốc: {', '.join(days)}."


@tc(2, "Thời khóa biểu hiển thị đủ môn, phòng học, tiết học và giảng viên", "Sinh viên đã đăng ký lớp học phần.", "Medium",
    ["Truy cập /sv/schedule.", "Kiểm tra từng buổi học có tên môn, phòng, tiết và giảng viên."],
    "Tài khoản SV002", "Mỗi buổi học hiển thị đủ: tên môn/mã lớp, phòng học, tiết học, giảng viên.")
def t02(c):
    c.login_sv()
    c.go(c.page("schedule"))
    t = c.text(); c.no_error(t)
    checks = {"môn học/mã lớp": r"môn|mã lớp|học phần|\b[A-Z]{2,5}\s?\d{3,4}\b",
              "phòng học": r"phòng|room|\bP\.?\s?\d{2,4}\b|\b[A-Z]{1,3}\d?\s?[-.]\s?\d{2,4}\b",
              "tiết học": r"tiết|\d{1,2}:\d{2}", "giảng viên": r"giảng viên|\bGV\b|\bTh\.?S\b|\bTS\b|\bPGS\b"}
    miss = [k for k, p in checks.items() if not re.search(p, t, re.I)]
    expect(not miss, "Thời khóa biểu thiếu thông tin: " + ", ".join(miss) +
           f" (nội dung trang: '{' '.join(t.split())[:200]}')")
    return "Thời khóa biểu hiển thị đủ môn học, phòng học, tiết học và giảng viên."


@tc(3, "Xem lịch sử đăng ký học phần", "Sinh viên đã đăng nhập.", "Medium",
    ["Truy cập trang Lịch sử đăng ký (/sv/history).", "Kiểm tra danh sách các học phần đã đăng ký."],
    "Tài khoản SV002", "Hiển thị danh sách lịch sử đăng ký học phần của sinh viên, không có lỗi hệ thống.")
def t03(c):
    c.login_sv()
    c.go(c.page("history"))
    t = c.text(); c.no_error(t)
    rows = c.data_rows()
    expect(rows > 0, "Trang lịch sử đăng ký không hiển thị dữ liệu nào dù SV002 đã đăng ký học phần")
    return f"Trang lịch sử đăng ký hiển thị {rows} dòng dữ liệu."


@tc(4, "Xem danh sách học phần đã đăng ký của sinh viên", "Sinh viên đã đăng ký ít nhất 1 lớp học phần.", "Medium",
    ["Truy cập menu 'Danh sách học phần' (/sv/courses).", "Kiểm tra danh sách học phần của sinh viên."],
    "Tài khoản SV002", "Hiển thị các học phần sinh viên đã đăng ký, không có lỗi hệ thống.")
def t04(c):
    c.login_sv()
    c.go(c.page("courses"))
    t = c.text(); c.no_error(t)
    rows = c.data_rows()
    expect(rows > 0, "Danh sách học phần trống dù SV002 đã đăng ký học phần (xem lịch sử đăng ký/thời khóa biểu)")
    return f"Danh sách học phần hiển thị {rows} học phần."


@tc(5, "Xem danh sách lớp học phần đang mở đăng ký", "Sinh viên đã đăng nhập thành công.", "High",
    ["Mở trang Đăng ký học phần (/sv/register).", "Kiểm tra danh sách lớp học phần."],
    "Tài khoản SV002", "Hiển thị đầy đủ mã lớp, tên môn học, số tín chỉ, lịch học, phòng học và sĩ số.")
def t05(c):
    c.login_sv()
    c.go(c.page("register"))
    t = c.text(); c.no_error(t)
    checks = {"mã lớp": r"mã lớp|mã học phần|mã", "tên môn học": r"tên môn|môn học|học phần",
              "số tín chỉ": r"tín chỉ|\btc\b", "lịch học": r"lịch|thứ|tiết",
              "phòng học": r"phòng|room", "sĩ số": r"sĩ số|sỉ số|\d+\s*/\s*\d+|đã đăng ký|còn lại|tối đa|slot|chỗ"}
    miss = [k for k, p in checks.items() if not re.search(p, t, re.I)]
    expect(not miss, "Danh sách lớp học phần thiếu thông tin: " + ", ".join(miss) +
           f" (các cột hiện có: {c.headers_text()})")
    return "Danh sách lớp học phần hiển thị đủ mã lớp, tên môn, tín chỉ, lịch học, phòng học, sĩ số."


@tc(6, "Xem chi tiết lớp học phần: giảng viên và lịch học", "Sinh viên đã đăng nhập, đang ở danh sách học phần.", "Low",
    ["Nhấn vào một học phần trong /sv/courses để mở trang chi tiết.", "Kiểm tra thông tin giảng viên và lịch học."],
    "Tài khoản SV002 - học phần đầu tiên trong danh sách", "Trang chi tiết hiển thị đầy đủ thông tin giảng viên và lịch học.")
def t06(c):
    c.login_sv()
    t = c.open_course_detail()
    miss = [k for k, p in {"giảng viên": r"giảng viên", "lịch học": r"lịch học|thứ|tiết|phòng"}.items()
            if not re.search(p, t, re.I)]
    expect(not miss, f"Trang chi tiết ({c.d.current_url}) thiếu thông tin: {', '.join(miss)}")
    return f"Trang chi tiết ({c.d.current_url}) hiển thị giảng viên và lịch học."


@tc(7, "Xem chi tiết lớp học phần: tỷ trọng điểm thành phần (CourseGradingPolicy)",
    "Sinh viên đã đăng nhập, đang ở danh sách học phần.", "Low",
    ["Nhấn vào một học phần trong /sv/courses để mở trang chi tiết.", "Kiểm tra đề cương, chính sách điểm và tỷ trọng điểm thành phần."],
    "Tài khoản SV002 - học phần đầu tiên trong danh sách", "Trang chi tiết hiển thị tỷ trọng điểm thành phần (QT/GK/CK) của học phần.")
def t07(c):
    c.login_sv()
    t = c.open_course_detail()
    expect(re.search(r"tỷ trọng|trọng số|chính sách|đề cương|\d+\s*%", t, re.I),
           f"Trang chi tiết lớp học phần ({c.d.current_url}) không hiển thị tỷ trọng điểm thành phần "
           f"(nội dung trang: '{' '.join(t.split())[:200]}')")
    return f"Trang chi tiết ({c.d.current_url}) hiển thị tỷ trọng điểm thành phần."


@tc(8, "Xem kết quả học tập và điểm tổng kết học phần", "Sinh viên đã được giảng viên nhập điểm thành phần.", "High",
    ["Truy cập menu 'Kết quả học tập' (/sv/grades).", "Đối chiếu điểm thành phần, điểm tổng kết hệ 10 và điểm chữ."],
    "Tài khoản SV002", "Bảng điểm hiển thị điểm thành phần, điểm tổng kết hệ 10 (dạng số) và điểm chữ hợp lệ.")
def t08(c):
    c.login_sv()
    c.go(c.page("grades"))
    c.no_error()
    rows_all = [(cols, r) for cols, rows in c.grade_rows() for r in rows]
    bad = []
    for cols, r in rows_all:
        tot, let = cell(r, cols, "total"), cell(r, cols, "letter")
        if is_placeholder(tot) and is_placeholder(let):
            continue
        if num(tot) is None or let not in VALID_LETTERS:
            bad.append(f"{cell(r, cols, 'name') or r[0]}: tổng kết='{tot}', chữ='{let}'")
    expect(not bad, "Điểm tổng kết/điểm chữ không hợp lệ: " + "; ".join(bad[:5]))
    cols, r = rows_all[0]
    return (f"Bảng điểm có {len(rows_all)} học phần; ví dụ '{cell(r, cols, 'name') or r[0]}': "
            f"tổng kết {cell(r, cols, 'total')}, điểm chữ {cell(r, cols, 'letter')}.")


@tc(9, "Điểm tổng kết và điểm chữ nằm trong phạm vi hợp lệ", "Sinh viên SV002 có điểm.", "Medium",
    ["Truy cập 'Kết quả học tập'.", "Kiểm tra mọi điểm tổng kết nằm trong 0-10 và điểm chữ thuộc A+..F."],
    "Tài khoản SV002", "Điểm hệ 10 trong khoảng 0-10; điểm chữ thuộc {A+, A, B+, B, C+, C, D+, D, F}.")
def t09(c):
    c.login_sv()
    c.go(c.page("grades"))
    bad, n = [], 0
    for cols, rows in c.grade_rows():
        for r in rows:
            tot, let = cell(r, cols, "total"), cell(r, cols, "letter")
            if num(tot) is not None:
                n += 1
                if not 0 <= num(tot) <= 10:
                    bad.append(f"tổng kết {tot} ngoài 0-10")
            if let and not is_placeholder(let) and let not in VALID_LETTERS:
                bad.append(f"điểm chữ '{let}' không hợp lệ")
    expect(not bad, "; ".join(bad[:5]))
    if n == 0:
        raise TestBlocked("Chưa có học phần nào có điểm tổng kết dạng số để kiểm tra")
    return f"{n} điểm tổng kết đều trong khoảng 0-10 và điểm chữ hợp lệ."


@tc(10, "Điểm tổng kết khớp công thức trọng số 20/30/50", "Sinh viên SV002 có đủ điểm QT, GK, CK.", "High",
    ["Truy cập 'Kết quả học tập'.", "Tính lại 20%*QT + 30%*GK + 50%*CK và so với điểm tổng kết hiển thị."],
    "Trọng số mặc định: QT 20%, GK 30%, CK 50% (sai số làm tròn 0.1)", "Điểm tổng kết hiển thị bằng điểm tính lại.")
def t10(c):
    c.login_sv()
    c.go(c.page("grades"))
    checked, bad = 0, []
    for cols, rows in c.grade_rows():
        if not {"qt", "gk", "ck", "total"} <= cols.keys():
            continue
        for r in rows:
            qt, gk, ck, tot = (num(cell(r, cols, k)) for k in ("qt", "gk", "ck", "total"))
            if None in (qt, gk, ck, tot):
                continue
            checked += 1
            calc = 0.2 * qt + 0.3 * gk + 0.5 * ck
            if abs(calc - tot) > 0.1:
                bad.append(f"{cell(r, cols, 'name') or r[0]}: hiển thị {tot}, tính được {calc:.2f}")
    if not checked:
        raise TestBlocked("Không có dòng nào đủ QT/GK/CK/Tổng kết dạng số để đối chiếu công thức")
    expect(not bad, "Điểm tổng kết sai so với công thức (nếu môn dùng trọng số khác thì cập nhật lại công thức): " + "; ".join(bad[:5]))
    return f"{checked} học phần có điểm tổng kết khớp công thức 20/30/50."


@tc(11, "Hiển thị điểm tổng kết khi sinh viên chưa có điểm cuối kỳ",
    "Sinh viên có điểm quá trình/giữa kỳ, điểm cuối kỳ đang để trống.", "Medium",
    ["Truy cập 'Kết quả học tập'.", "Quan sát cột điểm tổng kết và điểm chữ của môn chưa thi cuối kỳ."],
    "Điểm QT: 9.0, Điểm GK: 8.0, Điểm CK: (trống)",
    "Cột điểm tổng kết và điểm chữ hiển thị trạng thái 'Chưa có điểm' hoặc '-', không hiển thị 'F'.")
def t11(c):
    c.login_sv()
    c.go(c.page("grades"))
    found = []
    for cols, rows in c.grade_rows():
        if "ck" not in cols:
            continue
        for r in rows:
            if is_placeholder(cell(r, cols, "ck")) and not (is_placeholder(cell(r, cols, "qt")) and is_placeholder(cell(r, cols, "gk"))):
                found.append((cols, r))
    if not found:
        raise TestBlocked("SV002 không có môn nào đã có điểm QT/GK nhưng chưa có điểm cuối kỳ để kiểm tra")
    bad = []
    for cols, r in found:
        tot, let = cell(r, cols, "total"), cell(r, cols, "letter")
        if let.strip() == "F" or num(tot) is not None or (let and not is_placeholder(let)):
            bad.append(f"{cell(r, cols, 'name') or r[0]}: tổng kết='{tot}', điểm chữ='{let}'")
    expect(not bad, "Môn chưa có điểm cuối kỳ nhưng vẫn hiển thị điểm tổng kết/điểm chữ (gây hiểu nhầm): " + "; ".join(bad[:5]))
    return f"{len(found)} môn chưa có điểm cuối kỳ đều hiển thị 'Chưa có điểm' hoặc '-'."


@tc(12, "Xem thông báo hệ thống dành cho sinh viên", "Sinh viên đã đăng nhập.", "Low",
    ["Truy cập mục 'Thông báo' (/sv/notifications).", "Kiểm tra danh sách thông báo hiển thị."],
    "Tài khoản SV002", "Hiển thị danh sách thông báo của sinh viên, không có lỗi hệ thống.", component="Notifications")
def t12(c):
    c.login_sv()
    c.go(c.page("notifications"))
    t = c.text(); c.no_error(t)
    expect(len(t.strip()) > 50, "Trang thông báo gần như không có nội dung")
    return "Trang thông báo hiển thị bình thường, không có lỗi hệ thống."


@tc(13, "Thông báo sắp xếp theo thời gian giảm dần", "Sinh viên đã đăng nhập, có từ 2 thông báo trở lên.", "Low",
    ["Truy cập mục 'Thông báo'.", "Kiểm tra thứ tự thời gian các thông báo."],
    "Tài khoản SV002", "Thông báo mới nhất nằm trên cùng, sắp xếp theo thời gian giảm dần.", component="Notifications")
def t13(c):
    c.login_sv()
    c.go(c.page("notifications"))
    t = c.text(); c.no_error(t)
    dates = []
    for m in re.finditer(r"(\d{1,2})/(\d{1,2})/(\d{4})(?:\D{1,4}(\d{1,2}):(\d{2}))?|(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2}))?", t):
        g = m.groups()
        try:
            if g[2]:
                dates.append(datetime(int(g[2]), int(g[1]), int(g[0]), int(g[3] or 0), int(g[4] or 0)))
            else:
                dates.append(datetime(int(g[5]), int(g[6]), int(g[7]), int(g[8] or 0), int(g[9] or 0)))
        except ValueError:
            pass
    if len(dates) < 2:
        raise TestBlocked("Trang thông báo không có đủ (>=2) mốc thời gian để kiểm tra thứ tự sắp xếp")
    expect(all(a >= b for a, b in zip(dates, dates[1:])),
           "Danh sách thông báo KHÔNG sắp xếp theo thời gian giảm dần: " + ", ".join(d.strftime("%d/%m/%Y %H:%M") for d in dates[:6]))
    return f"Có {len(dates)} thông báo, sắp xếp đúng thứ tự thời gian giảm dần."


@tc(14, "Truy cập thời khóa biểu khi chưa đăng nhập", "Chưa đăng nhập (phiên làm việc trống).", "High",
    ["Mở trực tiếp URL /sv/schedule và /sv khi chưa đăng nhập.", "Kiểm tra chuyển hướng."],
    "URL: /sv/schedule, /sv", "Spring Security chuyển hướng về trang /login, không xem được dữ liệu.",
    component="Authentication", ttype="Security")
def t14(c):
    for p in ["/sv/schedule", "/sv"]:
        c.go(p, allow_login=True, allow_error=True)
        _, pwd = c.login_form()
        expect("/login" in c.d.current_url or pwd is not None,
               f"Chưa đăng nhập vẫn truy cập được {p} (URL: {c.d.current_url})")
    return "Cả /sv/schedule và /sv đều chuyển hướng về trang /login."


@tc(15, "Truy cập kết quả học tập khi chưa đăng nhập", "Chưa đăng nhập (phiên làm việc trống).", "High",
    ["Mở trực tiếp URL trang Kết quả học tập (/sv/grades) khi chưa đăng nhập.", "Kiểm tra chuyển hướng."],
    "URL: /sv/grades", "Bị chuyển hướng về /login, không xem được bảng điểm.",
    component="Authentication", ttype="Security")
def t15(c):
    path = c.page("grades")
    c.go(path, allow_login=True, allow_error=True)
    _, pwd = c.login_form()
    expect("/login" in c.d.current_url or pwd is not None, f"Chưa đăng nhập vẫn xem được {path} (URL: {c.d.current_url})")
    return f"{path} chuyển hướng về trang đăng nhập khi chưa đăng nhập."


@tc(16, "Sinh viên không được truy cập trang quản trị và giảng viên", "Người dùng đã đăng nhập bằng tài khoản Sinh viên (ROLE_STUDENT).", "High",
    ["Nhập trực tiếp URL /admin/dashboard và /gv trên thanh địa chỉ.", "Nhấn Enter."],
    "Tài khoản SV002; URL: /admin/dashboard, /gv", "Hệ thống chặn truy cập trái phép (403 Forbidden hoặc trang báo lỗi quyền truy cập).",
    component="Authorization", ttype="Security")
def t16(c):
    c.login_sv()
    for p in ["/admin/dashboard", "/gv"]:
        c.go(p, allow_login=True, allow_error=True)
        t = c.text()
        denied = p not in c.d.current_url or DENIED_RE.search(t) or NOTFOUND_RE.search(t)
        expect(denied, f"Tài khoản sinh viên vẫn truy cập được {p}")
    return "Sinh viên bị chặn (403/chuyển hướng) khi mở /admin/dashboard và /gv."


@tc(17, "Đăng xuất và không thể quay lại trang sinh viên", "Sinh viên đã đăng nhập thành công.", "High",
    ["Nhấn nút 'Đăng xuất' trên thanh điều hướng (xác nhận nếu hệ thống hỏi).", "Thử truy cập lại /sv/schedule."],
    "Tài khoản SV002", "Phiên đăng nhập bị hủy, truy cập lại /sv/schedule bị chuyển hướng về /login.",
    component="Authentication", ttype="Security")
def t17(c):
    c.login_sv()
    if not c.logout():
        raise TestBlocked("Không tìm thấy nút 'Đăng xuất' trên trang sinh viên")
    after = c.d.current_url
    c.go("/sv/schedule", allow_login=True, allow_error=True)
    _, pwd = c.login_form()
    expect("/login" in c.d.current_url or pwd is not None,
           f"Sau khi nhấn 'Đăng xuất' (URL ngay sau đó: {after}), mở /sv/schedule vẫn xem được "
           f"(URL: {c.d.current_url}; nội dung đầu trang: '{' '.join(c.text().split())[:120]}')")
    return f"Đăng xuất thành công (về {after}), truy cập lại /sv/schedule bị chuyển về trang đăng nhập."


@tc(18, "Menu sinh viên có đủ các mục chính", "Sinh viên đã đăng nhập.", "Low",
    ["Quan sát menu điều hướng sau khi đăng nhập.", "Kiểm tra các mục: Thời khóa biểu, Lịch sử đăng ký, Kết quả học tập, Thông báo."],
    "Tài khoản SV002", "Menu có đủ 4 mục: thời khóa biểu, lịch sử đăng ký, kết quả học tập, thông báo.", ttype="Usability")
def t18(c):
    c.login_sv()
    if not c.nav_found:
        raise TestBlocked("Không đọc được menu sinh viên khi khởi tạo (xem debug/nav_links.txt)")
    found = set(c.nav_found) | ({"notifications"} if c.notif_hint else set())
    miss = [NAV_LABEL[k] for k in ("schedule", "history", "grades", "notifications") if k not in found]
    expect(not miss, "Menu sinh viên thiếu mục: " + ", ".join(miss) + " (xem debug/nav_links.txt để biết menu thực tế)")
    return "Menu có đủ thời khóa biểu, lịch sử đăng ký, kết quả học tập, thông báo."


@tc(19, "Các trang trong menu sinh viên mở được, không báo lỗi", "Sinh viên đã đăng nhập.", "Medium",
    ["Lần lượt mở từng mục trong menu sinh viên.", "Kiểm tra không có trang 404/500 và không bị đẩy về trang đăng nhập."],
    "Tài khoản SV002; các link /sv/... trong menu", "Mọi trang trong menu tải bình thường, không có lỗi hệ thống.")
def t19(c):
    c.login_sv()
    if not c.nav_all:
        raise TestBlocked("Không đọc được danh sách link menu (xem debug/nav_links.txt)")
    bad = []
    for path in c.nav_all[:15]:
        c.d.get(c.base + path)
        c.settle()
        t = c.text()
        if "/login" in c.d.current_url:
            bad.append(f"{path}: bị chuyển về trang đăng nhập")
        elif SERVERERR_RE.search(t):
            bad.append(f"{path}: lỗi máy chủ")
        elif NOTFOUND_RE.search(t):
            bad.append(f"{path}: 404 không tìm thấy trang")
    expect(not bad, "Có trang trong menu bị lỗi: " + "; ".join(bad))
    return f"{min(len(c.nav_all), 15)} trang trong menu đều mở bình thường."


@tc(20, "Truy cập chi tiết lớp học phần không tồn tại", "Sinh viên đã đăng nhập.", "Low",
    ["Mở URL /sv/courses/99999999 (mã lớp không tồn tại)."], "Tài khoản SV002; URL: /sv/courses/99999999",
    "Hiển thị trang báo không tìm thấy / chuyển hướng, không lộ thông tin lỗi hệ thống (stack trace, lỗi 500).",
    ttype="Negative")
def t20(c):
    c.login_sv()
    c.go("/sv/courses/99999999", allow_login=True, allow_error=True)
    t = c.text()
    m = SERVERERR_RE.search(t)
    expect(not m, f"Mã lớp không tồn tại gây lỗi máy chủ/lộ thông tin lỗi: '...{snippet(t, m)}...'" if m else "")
    return f"Không lộ lỗi hệ thống (URL cuối: {c.d.current_url})."


# --------------------------------------------------------------------------------------
# 30 TEST CASE BỔ SUNG (số 21..50) - tất cả dùng SV002, kết quả do hệ thống thật quyết định
# --------------------------------------------------------------------------------------
def try_login(c, user, pwd, wait=4):
    """Điền form đăng nhập và bấm nút. True nếu rời khỏi /login (vào được hệ thống)."""
    c.d.get(c.base + "/login")
    c.settle()
    u, p = c.login_form()
    expect(u is not None and p is not None, "Không tìm thấy ô nhập tài khoản/mật khẩu trên trang đăng nhập")
    u.clear(); p.clear()
    if user:
        u.send_keys(user)
    if pwd:
        p.send_keys(pwd)
    c.submit_login()
    time.sleep(wait)
    return "/login" not in c.d.current_url


def names_in_courses(c):
    names = []
    for _, rows in c.tables():
        for r in rows:
            if is_empty_row(r):
                continue
            cand = [x for x in r if len(x) > 3 and num(x) is None and not re.fullmatch(r"[\d/:\-\s]+", x)]
            if cand:
                names.append(max(cand, key=len))
    return names


LETTER_RANK = {"A+": 9, "A": 8, "B+": 7, "B": 6, "C+": 5, "C": 4, "D+": 3, "D": 2, "F": 1}


@tc(21, "Trang chủ sinh viên hiển thị sau khi đăng nhập thành công", "Có tài khoản SV002.", "High",
    ["Mở /login, nhập SV002 và mật khẩu hợp lệ, bấm 'Đăng nhập'.", "Quan sát trang đích."],
    "Tài khoản SV002", "Hệ thống chuyển vào khu vực /sv, hiển thị nội dung trang chủ sinh viên, không lỗi.", component="Authentication")
def t21(c):
    c.login_sv()
    expect("/sv" in c.d.current_url, f"Sau đăng nhập không vào khu vực sinh viên (URL: {c.d.current_url})")
    t = c.text(); c.no_error(t)
    expect(len(t.strip()) > 30, "Trang chủ sinh viên không có nội dung")
    return f"Đăng nhập thành công, vào {c.d.current_url}."


@tc(22, "Đăng nhập sai mật khẩu bị từ chối", "Chưa đăng nhập.", "High",
    ["Mở /login.", "Nhập SV002 với mật khẩu sai, bấm 'Đăng nhập'."], "SV002 / sai_mat_khau_999",
    "Không vào được hệ thống, ở lại /login và hiển thị thông báo lỗi.", component="Authentication", ttype="Negative")
def t22(c):
    ok = try_login(c, SV[0], "sai_mat_khau_999")
    expect(not ok, f"Đăng nhập với mật khẩu sai vẫn vào được hệ thống (URL: {c.d.current_url})")
    return "Mật khẩu sai bị từ chối, ở lại trang đăng nhập."


@tc(23, "Đăng nhập để trống tài khoản và mật khẩu", "Chưa đăng nhập.", "Medium",
    ["Mở /login.", "Để trống cả hai ô rồi bấm 'Đăng nhập'."], "Username: (trống), Password: (trống)",
    "Không đăng nhập được, ở lại trang đăng nhập.", component="Authentication", ttype="Negative")
def t23(c):
    ok = try_login(c, "", "")
    expect(not ok, f"Để trống thông tin vẫn vào được hệ thống (URL: {c.d.current_url})")
    return "Form để trống không đăng nhập được."


@tc(24, "Đăng nhập bằng chuỗi SQL Injection bị từ chối", "Chưa đăng nhập.", "High",
    ["Mở /login.", "Nhập username \"' OR '1'='1' --\" và mật khẩu bất kỳ."], "Username: ' OR '1'='1' --",
    "Không đăng nhập được, không lộ lỗi SQL/lỗi máy chủ.", component="Authentication", ttype="Security")
def t24(c):
    ok = try_login(c, "' OR '1'='1' --", "abc")
    t = c.text(); m = SERVERERR_RE.search(t)
    expect(not ok, f"Chuỗi SQL Injection đăng nhập được vào hệ thống (URL: {c.d.current_url})")
    expect(not m, f"Chuỗi SQL Injection gây lỗi máy chủ: '...{snippet(t, m)}...'" if m else "")
    return "Chuỗi SQL Injection bị từ chối, không lộ lỗi."


@tc(25, "Sinh viên không truy cập được các trang quản trị sâu", "Đã đăng nhập SV002 (ROLE_STUDENT).", "High",
    ["Nhập trực tiếp /admin/users và /gv/grades trên thanh địa chỉ.", "Quan sát phản hồi."],
    "URL: /admin/users, /gv/grades", "Bị chặn (403/chuyển hướng/404), không xem được dữ liệu quản trị.",
    component="Authorization", ttype="Security")
def t25(c):
    c.login_sv()
    for p in ["/admin/users", "/gv/grades"]:
        c.go(p, allow_login=True, allow_error=True)
        t = c.text()
        expect(p not in c.d.current_url or DENIED_RE.search(t) or NOTFOUND_RE.search(t),
               f"Tài khoản sinh viên vẫn xem được {p} (nội dung: '{' '.join(t.split())[:120]}')")
    return "Sinh viên bị chặn khi truy cập /admin/users và /gv/grades."


@tc(26, "Thời khóa biểu hiển thị thông tin tiết học dạng số", "SV002 đã đăng ký lớp học phần.", "Medium",
    ["Truy cập /sv/schedule.", "Kiểm tra có thông tin tiết/giờ học."], "Tài khoản SV002",
    "Thời khóa biểu hiển thị tiết học hoặc giờ học (ví dụ 'Tiết 1-3' hoặc '07:00').")
def t26(c):
    c.login_sv(); c.go(c.page("schedule"))
    t = c.text(); c.no_error(t)
    expect(re.search(r"tiết\s*\d|\d{1,2}:\d{2}|\d+\s*-\s*\d+", t, re.I),
           f"Không thấy thông tin tiết/giờ học (nội dung: '{' '.join(t.split())[:160]}')")
    return "Thời khóa biểu có thông tin tiết/giờ học."


@tc(27, "Thời khóa biểu không hiển thị giá trị null/undefined", "SV002 đã đăng ký lớp học phần.", "Medium",
    ["Truy cập /sv/schedule.", "Tìm các từ 'null', 'undefined', 'NaN' trên trang."], "Tài khoản SV002",
    "Không có giá trị rỗng/thô (null, undefined, NaN) hiển thị cho người dùng.")
def t27(c):
    c.login_sv(); c.go(c.page("schedule"))
    t = c.text(); c.no_error(t)
    m = re.search(r"\bnull\b", t, re.I)
    expect(not m, f"Thời khóa biểu hiển thị 'null': '...{snippet(t, m)}...'" if m else "")
    return "Không có null/undefined/NaN trên thời khóa biểu."


@tc(28, "Môn trong thời khóa biểu khớp danh sách học phần", "SV002 đã đăng ký lớp học phần.", "High",
    ["Lấy tên môn ở /sv/courses.", "Mở /sv/schedule và đối chiếu tên môn."], "Tài khoản SV002",
    "Ít nhất một môn trong danh sách học phần xuất hiện trong thời khóa biểu.")
def t28(c):
    c.login_sv(); c.go(c.page("courses"))
    names = names_in_courses(c)
    if not names:
        raise TestBlocked("Không đọc được tên môn từ danh sách học phần để đối chiếu")
    c.go(c.page("schedule"))
    t = c.text().lower()
    hit = [n for n in names if n.lower() in t]
    expect(hit, f"Không môn nào trong danh sách học phần ({', '.join(names[:3])}) xuất hiện trong thời khóa biểu")
    return f"{len(hit)}/{len(names)} môn khớp giữa danh sách học phần và thời khóa biểu."


@tc(29, "Danh sách học phần có tiêu đề cột rõ ràng", "SV002 có học phần.", "Low",
    ["Truy cập /sv/courses.", "Quan sát tiêu đề các cột của bảng."], "Tài khoản SV002",
    "Bảng có tiêu đề cột (mã, tên môn, tín chỉ...).", ttype="Usability")
def t29(c):
    c.login_sv(); c.go(c.page("courses"))
    hs = [h for headers, _ in c.tables() for h in headers if h]
    if not c.tables():
        raise TestBlocked("Trang danh sách học phần không dùng <table> nên không kiểm tra được tiêu đề cột")
    expect(len(hs) >= 2, "Bảng danh sách học phần không có tiêu đề cột")
    return f"Các cột: {', '.join(hs)}."


@tc(30, "Số tín chỉ của học phần là số nguyên dương", "SV002 có học phần.", "Medium",
    ["Truy cập /sv/courses.", "Đọc cột tín chỉ."], "Tài khoản SV002", "Số tín chỉ nằm trong khoảng 1-10.")
def t30(c):
    c.login_sv(); c.go(c.page("courses"))
    vals = []
    for headers, rows in c.tables():
        idx = next((i for i, h in enumerate(headers) if re.search(r"tín chỉ|\btc\b", h, re.I)), None)
        if idx is None:
            continue
        vals += [r[idx] for r in rows if idx < len(r) and not is_empty_row(r)]
    if not vals:
        raise TestBlocked("Không tìm thấy cột 'Tín chỉ' trong danh sách học phần")
    bad = [v for v in vals if num(v) is None or not 1 <= num(v) <= 10 or num(v) != int(num(v))]
    expect(not bad, "Số tín chỉ không hợp lệ: " + ", ".join(bad[:5]))
    return f"{len(vals)} học phần có số tín chỉ hợp lệ."


@tc(31, "Danh sách học phần không trùng lặp dòng", "SV002 có học phần.", "Medium",
    ["Truy cập /sv/courses.", "So sánh các dòng dữ liệu."], "Tài khoản SV002", "Không có hai dòng học phần giống hệt nhau.")
def t31(c):
    c.login_sv(); c.go(c.page("courses"))
    rows = [tuple(r) for _, rs in c.tables() for r in rs if not is_empty_row(r)]
    if not rows:
        raise TestBlocked("Danh sách học phần không có dòng dữ liệu để kiểm tra trùng lặp")
    expect(len(rows) == len(set(rows)), f"Có dòng học phần bị trùng lặp ({len(rows) - len(set(rows))} dòng)")
    return f"{len(rows)} dòng, không trùng lặp."


@tc(32, "Trang đăng ký học phần có thao tác đăng ký", "SV002 đã đăng nhập.", "High",
    ["Truy cập /sv/register.", "Tìm nút hoặc liên kết 'Đăng ký'."], "Tài khoản SV002",
    "Mỗi lớp học phần có nút/liên kết để đăng ký hoặc hiển thị trạng thái.", ttype="Usability")
def t32(c):
    c.login_sv(); c.go(c.page("register"))
    els = c.d.find_elements(By.XPATH, "//button | //input[@type='submit'] | //a")
    hit = [e for e in els if e.is_displayed() and re.search(r"đăng ký|hủy|huỷ|đã đăng ký|đầy", (e.text or e.get_attribute("value") or ""), re.I)]
    expect(hit, "Không thấy nút/liên kết 'Đăng ký' hay trạng thái nào trên trang đăng ký học phần")
    return f"Tìm thấy {len(hit)} thao tác/trạng thái đăng ký."


@tc(33, "Sĩ số lớp không vượt quá sĩ số tối đa", "Có lớp học phần mở đăng ký.", "High",
    ["Truy cập /sv/register.", "Đọc sĩ số dạng 'hiện tại/tối đa'."], "Tài khoản SV002", "Sĩ số hiện tại <= sĩ số tối đa.")
def t33(c):
    c.login_sv(); c.go(c.page("register"))
    pairs = [(int(a), int(b)) for a, b in re.findall(r"\b(\d{1,3})\s*/\s*(\d{1,3})\b", c.text())
             if int(b) > 0 and int(b) <= 500]
    if not pairs:
        raise TestBlocked("Không có dữ liệu sĩ số dạng 'a/b' để kiểm tra")
    bad = [f"{a}/{b}" for a, b in pairs if a > b]
    expect(not bad, "Sĩ số vượt mức tối đa: " + ", ".join(bad[:5]))
    return f"{len(pairs)} lớp có sĩ số hợp lệ."


@tc(34, "Trang đăng ký học phần không hiển thị lỗi dữ liệu", "SV002 đã đăng nhập.", "Medium",
    ["Truy cập /sv/register.", "Quét nội dung tìm null/NaN/undefined."], "Tài khoản SV002", "Không có giá trị lỗi hiển thị.")
def t34(c):
    c.login_sv(); c.go(c.page("register"))
    t = c.text(); c.no_error(t)
    m = re.search(r"\bnull\b", t, re.I)
    expect(not m, f"Trang đăng ký hiển thị 'null': '...{snippet(t, m)}...'" if m else "")
    return "Không có giá trị lỗi trên trang đăng ký."


@tc(35, "Truy cập chi tiết lớp học phần với mã không hợp lệ (chữ)", "SV002 đã đăng nhập.", "Low",
    ["Mở /sv/courses/abc."], "URL: /sv/courses/abc", "Không lộ stack trace/lỗi 500.", ttype="Negative")
def t35(c):
    c.login_sv(); c.go("/sv/courses/abc", allow_login=True, allow_error=True)
    t = c.text(); m = SERVERERR_RE.search(t)
    expect(not m, f"Mã lớp không hợp lệ gây lỗi máy chủ: '...{snippet(t, m)}...'" if m else "")
    return f"Không lộ lỗi hệ thống (URL cuối: {c.d.current_url})."


@tc(36, "Lịch sử đăng ký có thông tin thời gian hoặc trạng thái", "SV002 đã đăng ký học phần.", "Medium",
    ["Truy cập /sv/history.", "Kiểm tra có cột thời gian/trạng thái."], "Tài khoản SV002",
    "Mỗi lượt đăng ký có thời gian hoặc trạng thái.")
def t36(c):
    c.login_sv(); c.go(c.page("history"))
    t = c.text(); c.no_error(t)
    expect(re.search(r"thời gian|ngày|trạng thái|thành công|đã hủy|\d{1,2}/\d{1,2}/\d{4}|\d{4}-\d{2}-\d{2}", t, re.I),
           f"Lịch sử đăng ký không có thời gian/trạng thái (cột: {c.headers_text()})")
    return f"Lịch sử đăng ký có thông tin thời gian/trạng thái (cột: {c.headers_text()})."


@tc(37, "Ngày trong lịch sử đăng ký hợp lệ", "SV002 đã đăng ký học phần.", "Low",
    ["Truy cập /sv/history.", "Kiểm tra các ngày hiển thị."], "Tài khoản SV002", "Ngày hợp lệ và không nằm ở tương lai xa.")
def t37(c):
    c.login_sv(); c.go(c.page("history"))
    ds = re.findall(r"(\d{1,2})/(\d{1,2})/(\d{4})", c.text())
    if not ds:
        raise TestBlocked("Lịch sử đăng ký không có ngày dạng dd/mm/yyyy để kiểm tra")
    bad = []
    for d_, m_, y in ds:
        try:
            dt = datetime(int(y), int(m_), int(d_))
            if dt > datetime.now().replace(year=datetime.now().year + 2):
                bad.append(f"{d_}/{m_}/{y} quá xa trong tương lai")
        except ValueError:
            bad.append(f"{d_}/{m_}/{y} không hợp lệ")
    expect(not bad, "Ngày không hợp lệ: " + "; ".join(bad[:5]))
    return f"{len(ds)} ngày hợp lệ."


@tc(38, "Bảng điểm có đủ các cột điểm thành phần và tổng kết", "SV002 có điểm.", "Medium",
    ["Truy cập /sv/grades.", "Kiểm tra tiêu đề cột."], "Tài khoản SV002", "Có cột QT/GK/CK, tổng kết và điểm chữ.")
def t38(c):
    c.login_sv(); c.go(c.page("grades"))
    tables = c.grade_rows()
    cols = tables[0][0]
    miss = [n for k, n in {"qt": "Quá trình", "gk": "Giữa kỳ", "ck": "Cuối kỳ", "total": "Tổng kết", "letter": "Điểm chữ"}.items() if k not in cols]
    expect(not miss, "Bảng điểm thiếu cột: " + ", ".join(miss) + f" (cột hiện có: {c.headers_text()})")
    return "Bảng điểm có đủ cột thành phần, tổng kết, điểm chữ."


@tc(39, "Điểm thành phần nằm trong khoảng 0-10", "SV002 có điểm.", "Medium",
    ["Truy cập /sv/grades.", "Kiểm tra QT, GK, CK."], "Tài khoản SV002", "Mọi điểm thành phần dạng số nằm trong 0-10.")
def t39(c):
    c.login_sv(); c.go(c.page("grades"))
    bad, n = [], 0
    for cols, rows in c.grade_rows():
        for r in rows:
            for k in ("qt", "gk", "ck"):
                v = num(cell(r, cols, k))
                if v is not None:
                    n += 1
                    if not 0 <= v <= 10:
                        bad.append(f"{k.upper()}={v}")
    expect(not bad, "Điểm thành phần ngoài 0-10: " + ", ".join(bad[:5]))
    if not n:
        raise TestBlocked("Không có điểm thành phần dạng số để kiểm tra")
    return f"{n} điểm thành phần hợp lệ."


@tc(40, "Điểm chữ tương ứng thứ tự với điểm hệ 10", "SV002 có từ 2 môn có điểm.", "High",
    ["Truy cập /sv/grades.", "So sánh điểm hệ 10 và điểm chữ giữa các môn."], "Tài khoản SV002",
    "Điểm hệ 10 cao hơn thì điểm chữ không thấp hơn.")
def t40(c):
    c.login_sv(); c.go(c.page("grades"))
    pairs = [(num(cell(r, cols, "total")), LETTER_RANK.get(cell(r, cols, "letter")))
             for cols, rows in c.grade_rows() for r in rows]
    pairs = sorted((a, b) for a, b in pairs if a is not None and b is not None)
    if len(pairs) < 2:
        raise TestBlocked("Cần ít nhất 2 môn có điểm hệ 10 và điểm chữ để so sánh")
    bad = [f"{a}->{b}" for (a, ra), (b, rb) in zip(pairs, pairs[1:]) if rb < ra]
    expect(not bad, "Điểm chữ không tương ứng thứ tự điểm số: " + "; ".join(bad[:5]))
    return f"{len(pairs)} môn có điểm chữ nhất quán với điểm số."


@tc(41, "Điểm trung bình tích lũy hiển thị trong thang hợp lệ", "SV002 có điểm.", "Medium",
    ["Truy cập /sv/grades.", "Tìm GPA / điểm trung bình tích lũy."], "Tài khoản SV002", "GPA nằm trong 0-4 (hoặc 0-10).")
def t41(c):
    c.login_sv(); c.go(c.page("grades"))
    t = c.text()
    m = re.search(r"(?:gpa|trung bình(?: tích lũy)?|tbtl|cgpa)\D{0,20}(\d+(?:[.,]\d+)?)", t, re.I)
    if not m:
        raise TestBlocked("Trang kết quả học tập không hiển thị GPA/điểm trung bình để kiểm tra")
    v = num(m.group(1))
    expect(v is not None and 0 <= v <= 10, f"GPA hiển thị không hợp lệ: {m.group(1)}")
    return f"GPA hiển thị {v}."


@tc(42, "Mỗi thông báo có tiêu đề hoặc nội dung", "SV002 có thông báo.", "Low",
    ["Truy cập /sv/notifications.", "Kiểm tra từng mục thông báo."], "Tài khoản SV002", "Không có thông báo rỗng.",
    component="Notifications")
def t42(c):
    c.login_sv(); c.go(c.page("notifications"))
    t = c.text(); c.no_error(t)
    items = [e for e in c.d.find_elements(By.CSS_SELECTOR, "li, .notification, .list-group-item, tbody tr") if e.is_displayed()]
    if not items:
        raise TestBlocked("Không nhận diện được danh sách mục thông báo")
    empty = [i for i in items if len(i.text.strip()) < 3]
    expect(not empty, f"Có {len(empty)} mục thông báo rỗng")
    return f"{len(items)} mục, không có mục rỗng."


@tc(43, "Thông báo không hiển thị mã HTML thô", "SV002 có thông báo.", "Medium",
    ["Truy cập /sv/notifications.", "Tìm thẻ HTML thô trong nội dung."], "Tài khoản SV002", "Không có <script>, &lt; hiển thị cho người dùng.",
    component="Notifications", ttype="Security")
def t43(c):
    c.login_sv(); c.go(c.page("notifications"))
    t = c.text()
    m = re.search(r"<\s*/?\s*(script|div|span|p|br|img)\b|&lt;|&gt;|&amp;", t, re.I)
    expect(not m, f"Thông báo hiển thị mã HTML thô: '...{snippet(t, m)}...'" if m else "")
    return "Không hiển thị mã HTML thô."


@tc(44, "Tải lại trang (F5) vẫn giữ phiên đăng nhập", "SV002 đã đăng nhập.", "Medium",
    ["Mở /sv/schedule.", "Nhấn F5 tải lại trang."], "Tài khoản SV002", "Vẫn ở /sv/schedule, không bị đăng xuất.", component="Authentication")
def t44(c):
    c.login_sv(); c.go(c.page("schedule"))
    c.d.refresh(); c.settle()
    expect("/login" not in c.d.current_url, f"Tải lại trang bị đăng xuất (URL: {c.d.current_url})")
    return "Tải lại trang vẫn giữ phiên."


@tc(45, "Nút Back sau khi đăng xuất không xem lại dữ liệu", "SV002 đã đăng nhập.", "High",
    ["Mở /sv/schedule rồi đăng xuất.", "Nhấn Back của trình duyệt và tải lại trang."], "Tài khoản SV002",
    "Không xem lại được dữ liệu sinh viên, bị chuyển về /login.", component="Authentication", ttype="Security")
def t45(c):
    c.login_sv(); c.go(c.page("schedule"))
    if not c.logout():
        raise TestBlocked("Không tìm thấy nút 'Đăng xuất' trên trang sinh viên")
    c.d.back(); time.sleep(1.5); c.d.refresh(); c.settle()
    _, pwd = c.login_form()
    expect("/login" in c.d.current_url or pwd is not None, f"Sau đăng xuất + Back vẫn xem được trang (URL: {c.d.current_url})")
    return "Back sau đăng xuất không xem lại được dữ liệu."


@tc(46, "Mọi trang sinh viên có tiêu đề tab (title)", "SV002 đã đăng nhập.", "Low",
    ["Mở lần lượt các trang trong menu.", "Đọc tiêu đề tab trình duyệt."], "Tài khoản SV002", "Mỗi trang có title không rỗng.", ttype="Usability")
def t46(c):
    c.login_sv()
    paths = c.nav_all[:6] or [c.page("schedule")]
    bad = []
    for p in paths:
        c.d.get(c.base + p); c.settle()
        if not c.d.title.strip():
            bad.append(p)
    expect(not bad, "Trang không có title: " + ", ".join(bad))
    return f"{len(paths)} trang đều có tiêu đề tab."


@tc(47, "Giao diện không tràn ngang trên màn hình điện thoại (375px)", "SV002 đã đăng nhập.", "Medium",
    ["Thu cửa sổ trình duyệt về 375px.", "Mở /sv/schedule và /sv/courses, kiểm tra thanh cuộn ngang."], "Tài khoản SV002",
    "Không bị tràn nội dung theo chiều ngang.", ttype="Usability")
def t47(c):
    c.login_sv()
    bad = []
    try:
        c.d.set_window_size(375, 800)
        for p in [c.page("schedule"), c.page("courses")]:
            c.d.get(c.base + p); c.settle()
            sw, cw = c.d.execute_script("return [document.documentElement.scrollWidth, document.documentElement.clientWidth]")
            if sw > cw + 8:
                bad.append(f"{p}: rộng {sw}px > {cw}px")
    finally:
        c.d.set_window_size(1440, 1000)
    expect(not bad, "Giao diện bị tràn ngang trên điện thoại: " + "; ".join(bad))
    return "Giao diện không bị tràn ngang ở 375px."


@tc(48, "Thời gian tải trang thời khóa biểu dưới 10 giây", "SV002 đã đăng nhập.", "Low",
    ["Mở /sv/schedule và đo thời gian tải."], "Tài khoản SV002", "Trang tải xong trong vòng 10 giây.", ttype="Performance")
def t48(c):
    c.login_sv()
    s = time.time(); c.d.get(c.base + c.page("schedule"))
    WebDriverWait(c.d, 30).until(lambda x: x.execute_script("return document.readyState") == "complete")
    dt = time.time() - s
    expect(dt < 10, f"Trang thời khóa biểu tải mất {dt:.1f}s (quá 10s)")
    return f"Trang tải trong {dt:.1f}s."


@tc(49, "Menu có nút đăng xuất trên trang sinh viên", "SV002 đã đăng nhập.", "Low",
    ["Quan sát thanh điều hướng.", "Tìm nút 'Đăng xuất'."], "Tài khoản SV002", "Có nút 'Đăng xuất' hiển thị.", ttype="Usability")
def t49(c):
    c.login_sv()
    els = c.d.find_elements(By.XPATH, "//*[self::a or self::button][contains(normalize-space(.),'Đăng xuất') or contains(@href,'logout')]")
    expect(els, "Không thấy nút 'Đăng xuất' trên trang sinh viên")
    return "Có nút Đăng xuất."


@tc(50, "Đăng nhập lại sau khi đăng xuất", "SV002 đã đăng xuất.", "Medium",
    ["Đăng nhập SV002, đăng xuất.", "Đăng nhập lại bằng SV002."], "Tài khoản SV002", "Đăng nhập lại thành công, vào /sv.",
    component="Authentication")
def t50(c):
    c.login_sv()
    if not c.logout():
        raise TestBlocked("Không tìm thấy nút 'Đăng xuất' trên trang sinh viên")
    ok = try_login(c, *SV, wait=5)
    expect(ok and "/sv" in c.d.current_url, f"Đăng nhập lại sau đăng xuất không thành công (URL: {c.d.current_url})")
    return "Đăng nhập lại thành công."


# --------------------------------------------------------------------------------------
# Runner + xuất CSV
# --------------------------------------------------------------------------------------
def make_driver(headless, download_dir):
    o = webdriver.ChromeOptions()
    o.add_argument("--window-size=1440,1000")
    o.add_argument("--lang=vi")
    if headless:
        o.add_argument("--headless=new")
    if hasattr(os, "geteuid") and os.geteuid() == 0:        # chạy root trong container/CI
        o.add_argument("--no-sandbox")
        o.add_argument("--disable-dev-shm-usage")
    o.add_argument("--disable-features=PasswordLeakDetection")
    o.add_experimental_option("prefs", {
        "download.default_directory": download_dir,
        "download.prompt_for_download": False,
        "credentials_enable_service": False,
        "profile.password_manager_enabled": False,
        "profile.password_manager_leak_detection": False
    })
    return webdriver.Chrome(options=o)


def warm_up(ctx, timeout):
    """Render (gói free) ngủ khi không dùng -> lần đầu có thể mất 30-90s để thức dậy."""
    print(f"Đang mở {ctx.base}/login (tối đa {timeout}s nếu server đang khởi động)...")
    end = time.time() + timeout
    while time.time() < end:
        try:
            ctx.d.get(ctx.base + "/login")
            if ctx.login_form()[1] is not None:
                return
        except Exception:
            pass
        time.sleep(3)
    print("CẢNH BÁO: không tải được trang đăng nhập, các test sẽ bị Blocked.")


def write_csv(results, path):
    with open(path, "w", newline="", encoding="utf-8-sig") as f:     # utf-8-sig: Excel/Jira đọc đúng tiếng Việt
        w = csv.writer(f)
        w.writerow(CSV_HEADER)
        for r in results:
            t, st = r["test"], r["status"]
            bug = f"[BUG-{t['key']}] {t['title']}: {r['actual']}" if st == "Fail" else ""
            w.writerow([t["key"], t["title"], t["pre"], t["priority"], t["steps"], t["data"], t["expected"],
                        r["actual"], st, bug, f"screenshots/member3/{r['shot']}" if r["shot"] else "",
                        STORY_ID, t["ttype"], t["component"], RELEASE,
                        "Blocked" if st == "Blocked" else "Executed", "", CREATOR])


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("--headless", action="store_true", help="chạy ẩn trình duyệt")
    ap.add_argument("--base-url", default=BASE_URL)
    ap.add_argument("--out-dir", default=os.path.dirname(os.path.abspath(__file__)))
    ap.add_argument("--only", nargs="*", type=int, help="chỉ chạy các case số 1..50, ví dụ: --only 8 9")
    ap.add_argument("--key-start", type=int, default=21,
                    help="số bắt đầu của mã UP-TC-xx (mặc định 21 để không trùng UP-TC-01..20 của trưởng nhóm)")
    ap.add_argument("--warmup-timeout", type=int, default=120)
    a = ap.parse_args(argv)

    for t in TESTS:
        t["key"] = f"UP-TC-{a.key_start + t['num'] - 1}"
    selected = [t for t in TESTS if not a.only or t["num"] in a.only]
    download_dir = tempfile.mkdtemp(prefix="member3_dl_")
    driver = make_driver(a.headless, download_dir)
    ctx = Ctx(driver, a.base_url, a.out_dir, download_dir)
    results = []
    try:
        warm_up(ctx, a.warmup_timeout)
        try:
            ctx.scan_nav()
            print("Menu sinh viên dò được:", {k: v for k, v in ctx.nav.items()})
        except Exception as e:
            print(f"CẢNH BÁO: không dò được menu sinh viên ({type(e).__name__}: {str(e)[:120]})")
        for t in selected:
            status, actual = "Pass", ""
            try:
                ctx.fresh()
                actual = t["fn"](ctx) or "Đạt yêu cầu."
            except TestFail as e:
                status, actual = "Fail", str(e)
            except TestBlocked as e:
                status, actual = "Blocked", str(e)
            except Exception as e:                                   # lỗi kỹ thuật (timeout, selector...)
                status = "Blocked"
                msg = str(e).strip().splitlines()[0][:200] if str(e).strip() else ""
                actual = f"Lỗi kỹ thuật khi chạy test: {type(e).__name__}: {msg}"
            try:
                shot = ctx.screenshot(t["key"], status, actual)
            except Exception:
                shot = ""
            results.append(dict(test=t, status=status, actual=actual, shot=shot))
            print(f"[{status.upper():7}] {t['key']} - {t['title']}\n          {actual}")
    finally:
        driver.quit()

    os.makedirs(a.out_dir, exist_ok=True)
    csv_path = os.path.join(a.out_dir, CSV_NAME)
    write_csv(results, csv_path)
    n = {s: sum(1 for r in results if r["status"] == s) for s in ("Pass", "Fail", "Blocked")}
    print(f"\nTổng {len(results)} case: Pass={n['Pass']}  Fail={n['Fail']}  Blocked={n['Blocked']}")
    print(f"CSV: {csv_path}\nẢnh: {ctx.shot_dir}\nDebug: {ctx.debug_dir}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
