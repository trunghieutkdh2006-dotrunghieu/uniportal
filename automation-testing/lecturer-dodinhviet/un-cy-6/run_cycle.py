"""Run the 50 lecturer cases of UN-CY-6 on a disposable UniPortal instance."""

import argparse
import csv
import hashlib
import io
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import traceback
from collections import Counter
from datetime import timedelta
from pathlib import Path
from zipfile import ZipFile

from bs4 import BeautifulSoup
from PIL import Image
from pypdf import PdfReader

SUITE = Path(__file__).resolve().parent
LECTURER_SUITE = SUITE.parent
REPOSITORY = SUITE.parents[2]
DEFAULT_JAR = REPOSITORY / "website" / "target" / "uniportal-1.0.0.jar"
CASES = {}

# Reuse the existing lecturer suite's runtime and HTTP helpers.
sys.path[:0] = [str(LECTURER_SUITE / "tests"), str(LECTURER_SUITE)]
from portal_http import TEST_PASSWORD, TestPortal, chrome_locations, html, text  # noqa: E402
from run_local import wait_for_app  # noqa: E402

G = "/gv/assignments"
S = "/sv/assignments"
PROFILE = "/gv/profile"
SEED_ENTRY = "BOOT-INF/classes/seed-data.json"
CHROME = next(
    (
        path
        for path in (
            os.environ.get("UNIPORTAL_CHROME"),
            *chrome_locations(),
            "google-chrome",
            "google-chrome-stable",
            "chromium",
            "chrome",
        )
        if path and shutil.which(path)
    ),
    None,
)


class CheckFailed(Exception):
    pass


class Blocked(Exception):
    pass


def test(num):
    def decorate(function):
        CASES[num] = function
        return function

    return decorate


def check(condition, observed):
    if not condition:
        raise CheckFailed(observed)


def make_seed(app_jar, fixture_jar):
    with ZipFile(app_jar) as source:
        seed = json.loads(source.read(SEED_ENTRY))
    for user in seed["users"]:
        user["full_name"] = f"Tài khoản thử {user['id']:02d}"
        user["email"] = user["phone"] = user["avatar_url"] = None
    for student in seed["students"]:
        n = student["id"]
        student.update(
            code=f"QASV{n:02d}",
            full_name="Minh An - Dữ liệu thử" if n == 1 else f"Sinh viên thử {n:02d}",
            email=None,
            phone=None,
        )
        user = next(u for u in seed["users"] if u["id"] == student["user_id"])
        user.update(username=f"qa-sv-{n:02d}", full_name=student["full_name"])
    for teacher in seed["lecturers"]:
        teacher.update(
            full_name=f"Giảng viên thử {teacher['id']:02d}", email=None, phone=None
        )
        next(u for u in seed["users"] if u["id"] == teacher["user_id"])["full_name"] = (
            teacher["full_name"]
        )
    section = {record["id"]: record for record in seed["course_sections"]}
    section[1].update(
        code="LA2401", room="P101", day_of_week=2, start_period=1, end_period=2
    )
    section[3].update(
        code="LB2401", room="P202", day_of_week=4, start_period=3, end_period=4
    )
    section[5].update(code="QA-EMPTY-01", lecturer_id=8)
    section[7].update(code="QA-OLD-01")
    section[11].update(lecturer_id=2)
    roster = dict(section[5], id=110, code="QA-ROSTER-01")
    seed["course_sections"].append(roster)
    record = dict(seed["enrollments"][0], id=211, student_id=1, section_id=110)
    seed["enrollments"].extend(
        [
            record,
            dict(record, id=212, student_id=2, status="CANCELLED"),
            dict(record, id=213, student_id=10, section_id=1, status="CANCELLED"),
        ]
    )
    with ZipFile(app_jar) as original, ZipFile(fixture_jar, "w") as updated:
        for entry in original.infolist():
            value = (
                json.dumps(seed, ensure_ascii=False).encode("utf-8")
                if entry.filename == SEED_ENTRY
                else original.read(entry)
            )
            updated.writestr(entry, value)
    return seed


class Portal(TestPortal):
    def __init__(self, base, seed, reports):
        self.reports = reports
        self.last_response = None
        super().__init__(base, seed)
        self.b = next(s for s in self.sections if s["id"] == 3)
        self.student2 = next(p for p in seed["students"] if p["id"] == 2)
        self.second = self.login(self.username(self.student2), TEST_PASSWORD, "/sv")
        self.empty_class = self.login("GV008", TEST_PASSWORD, "/gv")
        self.empty_lecturer = self.login("GV007", TEST_PASSWORD, "/gv")

    def get(self, session, path, params=None):
        response = session.get(self.base_url + path, params=params, timeout=15)
        self.last_response = response
        response.raise_for_status()
        return response

    def post(self, session, form_page, path, data, files=None):
        token = html(self.get(session, form_page)).select_one('input[name="_csrf"]')
        if not token:
            raise Blocked(f"Không tìm thấy biểu mẫu cần thiết tại {form_page}.")
        payload = {"_csrf": token["value"], **data}
        response = session.post(
            self.base_url + path,
            data=payload,
            files=files,
            timeout=15,
            headers={"Referer": self.base_url + form_page},
        )
        self.last_response = response
        response.raise_for_status()
        return response

    def assignment(
        self,
        label,
        *,
        section=None,
        due=None,
        description="Bài tập dữ liệu thử",
        grace=15,
        attempts=3,
        cutoff=None,
    ):
        section = section or self.section
        due = due or self.date_in_vietnam() + timedelta(days=1)
        payload = {
            "sectionId": section["id"],
            "title": label,
            "description": description,
            "dueDate": due.isoformat(timespec="minutes"),
            "gracePeriodMinutes": grace,
            "maxAttempts": attempts,
            "penaltyPercentPerUnit": 10,
            "penaltyUnit": "DAY",
        }
        if cutoff:
            payload["cutoffDate"] = cutoff.isoformat(timespec="minutes")
        reply = self.post(self.gv, G, G + "/create", payload)
        if "Đã giao bài tập" not in text(reply):
            raise Blocked("Không tạo được bài tập dữ liệu thử " + label + ".")
        button = self.assignment_edit_button(label)
        key = button.get("data-id")
        if not key:
            key = (
                button.find_parent("tr")
                .select_one('form[action$="/delete"]')["action"]
                .split("/")[-2]
            )
        return int(key)

    def student_submit(self, assignment, content, session=None):
        session = session or self.sv
        return self.post(
            session,
            f"{S}?selectedId={assignment}",
            f"{S}/{assignment}/submit",
            {"content": content},
        )

    def submit_fixture(self, assignment, content, session=None):
        response = self.student_submit(assignment, content, session)
        if "Đã xác nhận nộp bài" not in text(response):
            raise Blocked(
                f"Tạo dữ liệu bài nộp thử không thành công cho bài {assignment}."
            )
        return response

    def assignment_page(self, key=None, **params):
        if key is not None:
            params["selectedAssignmentId"] = key
        return html(self.get(self.gv, G, params))

    def sub_refs(self, key):
        soup = self.assignment_page(key)
        refs = {}
        for link in soup.select('a[href*="selectedSubId="]'):
            m = re.search(r"selectedSubId=(\d+)", link["href"])
            if m:
                refs.setdefault(int(m[1]), link.get_text(" ", strip=True))
        return refs

    def pick_submission(self, key, code):
        for ref, label in self.sub_refs(key).items():
            if code in label:
                return ref
        raise Blocked(f"Không tìm thấy bài nộp của {code} trong dữ liệu thử.")

    def mark(self, key, score, note, sub=None):
        url = f"{G}?selectedAssignmentId={key}"
        if sub:
            url += f"&selectedSubId={sub}"
        form = html(self.get(self.gv, url)).select_one('form[action$="/grade"]')
        if not form:
            raise Blocked("Không có biểu mẫu chấm trong bài nộp thử.")
        return self.post(
            self.gv, url, form["action"], {"rawScore": score, "feedback": note}
        )

    def grades(self):
        return self.course_grade_fields()

    def set_grades(self, updates):
        fields = self.grades()
        for eid, mid, fin in updates:
            fields["mid_" + str(eid)] = mid
            fields["fin_" + str(eid)] = fin
        return self.post(self.gv, self.grades_path, self.grades_path, fields)


def area(response):
    soup = html(response)
    return soup.select_one("main") or soup


def roster_codes(response):
    return [
        x.get_text(strip=True)
        for x in area(response).select("tbody tr td")
        if re.fullmatch(r"QASV\d+", x.get_text(strip=True))
    ]


def metric(response, label):
    root = area(response)
    node = root.find(string=lambda t: t and t.strip() == label)
    return (
        node.parent.find_next_sibling().get_text(strip=True)
        if node and node.parent.find_next_sibling()
        else None
    )


def titles(soup):
    return {node["data-title"] for node in soup.select("button[data-title]")}


def row_for(soup, title):
    for row in soup.select("tbody tr"):
        if any(cell.get_text(" ", strip=True) == title for cell in row.select("td")):
            return [cell.get_text(" ", strip=True) for cell in row.select("td")]
    return []


def extract_fields(soup, selector):
    return {node["name"]: node.get("value", "") for node in soup.select(selector)}


def contains(root, value):
    return value in root.get_text(" ", strip=True)


def status_of(p, title):
    row = row_for(p.assignment_page(), title)
    return " ".join(row)


@test(1)
def count_current_classes(p):
    page = p.get(p.gv, "/gv")
    count = metric(page, "Lớp học phần phụ trách")
    root = area(page)
    check(
        count == "2" and not contains(root, "QA-OLD-01"),
        f"Tổng số lớp hiển thị {count}. Lớp cũ xuất hiện: {contains(root, 'QA-OLD-01')}.",
    )
    return "Tổng quan hiển thị 2 lớp hiện hành LA2401, LB2401; QA-OLD-01 không bị cộng vào học kỳ hiện hành."


@test(2)
def count_enrollments(p):
    page = p.get(p.gv, "/gv")
    count = metric(page, "Tổng sinh viên")
    check(
        count == "5", f"Tổng lượt đăng ký hiển thị {count}, kỳ vọng 5 từ hai lớp thử."
    )
    return "Tổng quan hiển thị 5 lượt đăng ký (3+2), không tính lượt đã hủy."


@test(3)
def list_assigned_classes(p):
    page = area(p.get(p.gv, "/gv/classes"))
    actual = {
        a["href"]
        for a in page.select("a[href]")
        if re.fullmatch(r"/gv/classes/\d+", a["href"])
    }
    check(
        actual == {"/gv/classes/1", "/gv/classes/3"},
        f"Liên kết lớp nhìn thấy: {sorted(actual)}.",
    )
    return "Danh sách lớp của giảng viên mẫu chỉ có LA2401 và LB2401, không thấy lớp giảng viên khác."


@test(4)
def show_class_roster(p):
    codes = roster_codes(p.get(p.gv, "/gv/classes/3"))
    check(
        set(codes) == {"QASV02", "QASV06"} and len(codes) == 2,
        f"Roster lớp thử LB2401: {codes}.",
    )
    return "Roster LB2401 hiển thị đúng 2 mã QASV02 và QASV06. Sinh viên chỉ thuộc lớp đối chiếu không xuất hiện."


@test(5)
def exclude_cancelled_enrollment(p):
    codes = roster_codes(p.get(p.empty_class, "/gv/classes/110"))
    check(codes == ["QASV01"], f"Roster có các mã {codes}, kỳ vọng duy nhất QASV01.")
    return "Lớp QA-ROSTER-01 chỉ hiển thị QASV01. QASV02 đã hủy đăng ký và không xuất hiện."


@test(6)
def show_empty_class_roster(p):
    page = p.get(p.empty_class, "/gv/classes/5")
    root = area(page)
    check(
        not roster_codes(page) and root.select_one("tbody td[colspan]") is not None,
        f"Roster lớp trống có mã {roster_codes(page)} hoặc thiếu trạng thái trống.",
    )
    return "Lớp QA-EMPTY-01 không có lượt đăng ký còn hiệu lực và giao diện hiển thị hàng trạng thái trống."


@test(7)
def show_week_schedule(p):
    page = area(p.get(p.gv, "/gv/schedule"))
    patterns = [("LA2401", "Tiết 1-2", "P101"), ("LB2401", "Tiết 3-4", "P202")]
    for code, period, room in patterns:
        check(
            contains(page, code) and contains(page, period) and contains(page, room),
            f"Lịch thiếu thông tin của {code} / {period} / {room}.",
        )
        node = page.find(string=lambda s: s and code in s)
        card = (
            next(
                (ancestor for ancestor in node.parents if contains(ancestor, room)),
                None,
            )
            if node
            else None
        )
        check(
            card is not None and contains(card, period),
            f"Lớp {code} không cùng khối hiển thị với tiết và phòng tương ứng.",
        )
    check(
        contains(page, "Thứ 2") and contains(page, "Thứ 4"),
        "Thiếu Thứ 2 hoặc Thứ 4 trên lịch.",
    )
    return "Lịch có LA2401 Thứ 2, tiết 1–2, P101 và LB2401 Thứ 4, tiết 3–4, P202."


@test(8)
def show_unassigned_schedule(p):
    page = area(p.get(p.empty_lecturer, "/gv/schedule"))
    txt = page.get_text(" ", strip=True)
    check(
        re.search(r"Chưa có|Không có", txt, re.I)
        and "LA2401" not in txt
        and "LB2401" not in txt,
        f"Lịch giảng viên không phân công thiếu trạng thái trống hoặc xuất hiện lớp khác: {txt[-170:]}.",
    )
    return "Giảng viên chưa có phân công thấy thông báo lịch trống và không thấy lớp của tài khoản khác."


@test(9)
def search_student_by_code(p):
    actual = roster_codes(p.get(p.gv, "/gv/students", {"q": "QASV01"}))
    check(actual == ["QASV01"], f"Tìm QASV01 trả về {actual}.")
    return "Tìm MSSV QASV01 chỉ trả dòng của sinh viên tương ứng."


@test(10)
def search_student_by_name(p):
    actual = roster_codes(p.get(p.gv, "/gv/students", {"q": "Minh An"}))
    check(actual == ["QASV01"], f"Tìm Minh An trả về {actual}.")
    return "Tìm theo họ tên Minh An trả đúng QASV01 trong lớp phụ trách."


@test(11)
def search_student_by_section(p):
    result = p.get(p.gv, "/gv/students", {"q": "LA2401"})
    page = area(result)
    codes = [
        row.get_text(" ", strip=True)
        for row in page.select("tbody tr")
        if "QASV" in row.get_text()
    ]
    check(
        len(codes) == 3
        and all("LA2401" in row and "LB2401" not in row for row in codes),
        "Tìm mã LA2401 trả " + str(codes),
    )
    return "Tìm theo mã lớp LA2401 trả đúng 3 dòng của lớp đó, không có LB2401."


@test(12)
def show_enrollment_notification(p):
    root = area(p.get(p.gv, "/gv/notifications"))
    expected = "Sinh viên QASV01 - Minh An - Dữ liệu thử đã đăng ký lớp LA2401."
    check(
        contains(root, expected),
        "Không thấy dòng thông báo đăng ký có đủ MSSV, tên thử và mã lớp.",
    )
    return "Thông báo hiển thị QASV01 - Minh An - Dữ liệu thử đã đăng ký lớp LA2401."


@test(13)
def show_empty_notifications(p):
    root = area(p.get(p.empty_lecturer, "/gv/notifications"))
    check(
        "Chưa có thông báo" in " ".join(root.get_text(" ", strip=True).split())
        and not contains(root, "QASV01"),
        "Trang thông báo của giảng viên chưa có đăng ký thiếu trạng thái trống.",
    )
    return "Tài khoản chưa có lượt đăng ký hiển thị thông báo trống."


@test(14)
def update_contact_details(p):
    expected = {"email": "gv-a@example.test", "phone": "0900000001"}
    p.post(p.gv, PROFILE, PROFILE, expected)
    page = area(p.get(p.gv, PROFILE))
    vals = extract_fields(page, 'input[name="email"], input[name="phone"]')
    check(vals == expected, f"Sau tải lại hồ sơ có email/điện thoại mẫu {vals}.")
    return (
        "Email và số điện thoại giả lập đã lưu và hiển thị đúng sau khi tải lại hồ sơ."
    )


@test(15)
def update_avatar(p):
    avatar = io.BytesIO()
    Image.new("RGB", (40, 40), (30, 123, 156)).save(avatar, format="PNG")
    before = area(p.get(p.gv, PROFILE)).select_one("#avatar-preview")
    p.post(
        p.gv,
        PROFILE,
        PROFILE,
        {"email": "gv-a@example.test", "phone": "0900000001"},
        files={"avatar": ("avatar-test.png", avatar.getvalue(), "image/png")},
    )
    page = area(p.get(p.gv, PROFILE))
    image = page.select_one("#avatar-preview")
    src = image.get("src", "") if image else ""
    check(
        image and src and (not before or src != before.get("src")),
        "Đã gửi PNG hợp lệ nhưng ảnh hồ sơ không được cập nhật.",
    )
    loaded = p.get(p.gv, src)
    decoded = Image.open(io.BytesIO(loaded.content)).convert("RGB")
    expected = Image.open(io.BytesIO(avatar.getvalue())).convert("RGB")
    check(
        decoded.size == expected.size and decoded.tobytes() == expected.tobytes(),
        "URL ảnh mới không trả lại nội dung hình PNG đã tải lên.",
    )
    return "Ảnh đại diện PNG mới xuất hiện sau tải lại và máy chủ trả đúng nội dung tệp PNG."


@test(16)
def change_password(p):
    new = "QaCycleSix-2026-Local!"
    response = p.post(
        p.gv,
        PROFILE,
        PROFILE + "/password",
        {"currentPassword": TEST_PASSWORD, "newPassword": new, "confirmPassword": new},
    )
    check(
        "Đã đổi mật khẩu thành công" in text(response),
        "Đổi mật khẩu của tài khoản thử không có xác nhận thành công.",
    )
    fresh = p.login("GV001", new, "/gv")
    fresh.close()
    p.post(
        p.gv,
        PROFILE,
        PROFILE + "/password",
        {
            "currentPassword": new,
            "newPassword": TEST_PASSWORD,
            "confirmPassword": TEST_PASSWORD,
        },
    )
    return "Đổi mật khẩu thành công, đăng nhập được bằng mật khẩu mới trong phiên khác, rồi khôi phục tài khoản thử."


@test(17)
def reject_incorrect_current_password(p):
    new = "QaCycleSix-Invalid-Only!"
    response = p.post(
        p.gv,
        PROFILE,
        PROFILE + "/password",
        {
            "currentPassword": "current-is-wrong",
            "newPassword": new,
            "confirmPassword": new,
        },
    )
    check(
        "Mật khẩu hiện tại không đúng" in text(response),
        "Thiếu thông báo từ chối đổi khi mật khẩu hiện tại sai.",
    )
    p.login("GV001", TEST_PASSWORD, "/gv").close()
    return "Ứng dụng báo mật khẩu hiện tại không đúng. Phiên đăng nhập mới vẫn dùng được mật khẩu cũ của fixture."


@test(18)
def show_gradebook(p):
    actual = extract_fields(
        area(p.get(p.gv, "/gv/classes/3/grades")),
        'input[name^="mid_"], input[name^="fin_"]',
    )
    check(
        set(actual) == {"mid_4", "mid_9", "fin_4", "fin_9"},
        f"Các ô điểm của lớp LB2401: {sorted(actual)}.",
    )
    return "Mở bảng điểm LB2401 có đúng hai dòng với ô giữa kỳ và cuối kỳ cho từng sinh viên."


@test(19)
def save_midterm_and_final(p):
    p.set_grades([(1, "8.0", "9.0")])
    actual = p.course_grades()
    check(actual == (8, 9), f"Điểm lưu lại của QASV01: {actual}.")
    return "Tải lại bảng điểm thấy giữa kỳ 8,0 và cuối kỳ 9,0 đúng dòng QASV01."


@test(20)
def save_multiple_students(p):
    p.set_grades([(1, "7.5", "9.0"), (3, "6.0", "8.5")])
    values = p.grades()
    found = tuple(float(values[x]) for x in ("mid_1", "fin_1", "mid_3", "fin_3"))
    check(found == (7.5, 9, 6, 8.5), f"Hai bộ điểm lưu được theo thứ tự MSSV: {found}.")
    return "Một lần lưu cập nhật hai dòng: QASV01 7,5/9,0 và QASV02 6,0/8,5."


@test(21)
def save_grade_boundaries(p):
    p.set_grades([(1, "0", "10")])
    actual = p.course_grades()
    check(actual == (0, 10), f"Hai giá trị biên sau tải lại là {actual}.")
    return "Điểm biên 0 và 10 được lưu, hiển thị đúng sau khi tải lại bảng."


@test(22)
def reject_grade_above_ten(p):
    p.set_grades([(1, "8", "8")])
    response = p.set_grades([(1, "8", "10.1")])
    msg = "0 - 10" in text(response)
    actual = p.course_grades()
    check(
        msg and actual == (8, 8),
        f"Nhập cuối kỳ 10,1. Có thông báo miền điểm: {msg}. Điểm đọc lại: {actual}.",
    )
    return "Điểm cuối kỳ 10,1 bị từ chối; tải lại vẫn hiện điểm cũ 8,0."


@test(23)
def reject_negative_grade(p):
    p.set_grades([(1, "8", "8")])
    response = p.set_grades([(1, "-0.1", "8")])
    msg = "0 - 10" in text(response)
    actual = p.course_grades()
    check(
        msg and actual == (8, 8),
        f"Nhập giữa kỳ -0,1. Có thông báo miền điểm: {msg}. Điểm đọc lại: {actual}.",
    )
    return "Điểm giữa kỳ -0,1 bị từ chối; tải lại vẫn hiện điểm giữa kỳ cũ 8,0."


@test(24)
def leave_final_grade_empty(p):
    p.set_grades([(3, "7", "")])
    out = p.grades()
    check(
        float(out["mid_3"]) == 7 and out["fin_3"] == "",
        f"Điểm giữa kỳ và cuối kỳ đọc lại: {out.get('mid_3')}, {out.get('fin_3')!r}.",
    )
    return "Giữa kỳ 7,0 được lưu, cuối kỳ của QASV02 vẫn là ô trống."


@test(25)
def create_assignment(p):
    key = p.assignment("GV50 BTVN-01")
    display = area(p.get(p.sv, S, {"selectedId": key}))
    edit = p.assignment_edit_button("GV50 BTVN-01")
    check(
        contains(display, "GV50 BTVN-01")
        and edit.get("data-section") == "1"
        and edit.get("data-due"),
        "Bài mới thiếu lớp/hạn hoặc không hiện với sinh viên thử đã đăng ký lớp.",
    )
    return "Tạo được bài GV50 BTVN-01, có hạn nộp và thuộc LA2401. Tài khoản sinh viên lớp thấy bài."


@test(26)
def save_multiline_description(p):
    desc = "Nộp báo cáo\nĐính kèm sơ đồ"
    p.assignment("GV50 Mo ta", description=desc)
    returned = p.assignment_edit_button("GV50 Mo ta").get("data-desc")
    check(returned == desc, f"Mô tả đọc lại từ nút Sửa là {returned!r}.")
    return "Mở lại bài tập thấy đúng hai dòng “Nộp báo cáo” và “Đính kèm sơ đồ”, còn nguyên dấu và thứ tự."


def chrome_file(input_path, parameters):
    if not CHROME:
        raise Blocked("Thiếu Chrome để kiểm tra thao tác trình duyệt.")
    with tempfile.TemporaryDirectory(prefix="gv50-chrome-") as tmp:
        command = [
            CHROME,
            "--headless",
            "--disable-gpu",
            "--no-first-run",
            "--disable-background-networking",
            "--no-pdf-header-footer",
            "--timeout=4500",
            f"--user-data-dir={tmp}",
        ]
        return subprocess.run(
            command + parameters + [input_path.as_uri()],
            cwd=input_path.parent,
            check=True,
            timeout=35,
            capture_output=True,
        )


@test(27)
def reject_missing_title(p):
    current = p.get(p.gv, G)
    form = html(current).select_one('form[action="/gv/assignments/create"]')
    if not form:
        raise Blocked("Không tìm thấy biểu mẫu Tạo bài tập.")
    fixtures = p.reports / "validate-title.html"
    probes = """<pre id="result"></pre><script>
    const f=document.querySelector('form'); const input=f.elements.title;
    f.elements.sectionId.value='1'; f.elements.dueDate.value='2030-01-01T12:00';
    input.value=''; let sent=false; f.addEventListener('submit', e=>{e.preventDefault();sent=true;});
    f.requestSubmit(); document.getElementById('result').textContent=
      JSON.stringify({sent,required:input.required,valueMissing:input.validity.valueMissing});
    </script>"""
    fixtures.write_text('<meta charset="utf-8">' + str(form) + probes, encoding="utf-8")
    rendered = chrome_file(fixtures, ["--dump-dom"]).stdout
    observed = json.loads(
        BeautifulSoup(rendered, "html.parser").select_one("#result").get_text()
    )
    check(
        observed == {"sent": False, "required": True, "valueMissing": True},
        f"Chrome thử gửi mẫu bỏ tiêu đề: {observed}.",
    )
    return "Chrome kiểm tra mẫu thật của màn hình Tạo bài tập. Bỏ trống tiêu đề làm báo thiếu dữ liệu và biểu mẫu không được gửi."


@test(28)
def postpone_assignment_due_date(p):
    before = p.date_in_vietnam() + timedelta(days=1)
    key = p.assignment("GV50 BTVN-DATE", due=before)
    new = (before + timedelta(days=1)).isoformat(timespec="minutes")
    response = p.post(
        p.gv,
        G,
        f"{G}/{key}/edit",
        {"sectionId": 1, "title": "GV50 BTVN-DATE", "dueDate": new},
    )
    edit = p.assignment_edit_button("GV50 BTVN-DATE")
    check(
        "Đã cập nhật bài tập" in text(response)
        and edit.get("data-due", "").startswith(new),
        f"Mốc hạn sau sửa đọc lại là {edit.get('data-due')}, mong đợi {new}.",
    )
    return "Lưu và tải lại cho thấy cùng bài tập đã được dời hạn thêm một ngày."


@test(29)
def rename_assignment(p):
    key = p.assignment("GV50 BTVN-NAME")
    title = "GV50 BTVN-Renamed"
    p.post(
        p.gv,
        G,
        f"{G}/{key}/edit",
        {
            "sectionId": 1,
            "title": title,
            "dueDate": (p.date_in_vietnam() + timedelta(days=1)).isoformat(
                timespec="minutes"
            ),
        },
    )
    new = titles(p.assignment_page(q=title))
    old = titles(p.assignment_page(q="GV50 BTVN-NAME"))
    check(new == {title} and not old, f"Tìm tên mới trả {new}; tìm tên cũ trả {old}.")
    return "Tìm tên mới thấy một bài. Tìm tên cũ không còn bản ghi bài tập."


@test(30)
def delete_empty_assignment(p):
    x = "GV50 BTVN-Delete-X"
    y = "GV50 BTVN-Control-Y"
    key = p.assignment(x)
    p.assignment(y)
    result = p.post(p.gv, G, f"{G}/{key}/delete", {})
    actual = titles(p.assignment_page(q="GV50 BTVN-"))
    check(
        "Đã xóa bài tập" in text(result) and x not in actual and y in actual,
        f"Sau xóa dữ liệu thử, X còn: {x in actual}. Y còn: {y in actual}.",
    )
    return "Xóa bài thử X chưa có bài nộp thành công. X mất, bài đối chiếu Y vẫn còn."


@test(31)
def search_assignment_by_title(p):
    p.assignment("GV50 Phân tích dữ liệu")
    p.assignment("GV50 Kỹ thuật kiểm thử")
    actual = titles(p.assignment_page(q="phân tích"))
    check(
        actual == {"GV50 Phân tích dữ liệu"},
        f"Kết quả tìm theo phần tiêu đề: {sorted(actual)}.",
    )
    return "Từ khóa “phân tích” tìm đúng bài Phân tích dữ liệu, bài thử tên khác không xuất hiện."


@test(32)
def filter_assignments_by_section(p):
    a, b = "GV50 F32-LopA", "GV50 F32-LopB"
    p.assignment(a)
    p.assignment(b, section=p.b)
    actual = titles(p.assignment_page(sectionId=1, q="GV50 F32"))
    check(actual == {a}, f"Lọc lớp LA2401 trả: {sorted(actual)}.")
    return "Lọc lớp LA2401 chỉ thấy bài thử của lớp A, loại bài lớp LB2401."


@test(33)
def filter_waiting_for_grading(p):
    wait = "GV50 F33-Cho"
    draft = "GV50 F33-Nhap"
    done = "GV50 F33-Xong"
    waiting = p.assignment(wait)
    p.assignment(draft)
    graded = p.assignment(done)
    p.submit_fixture(waiting, "Chưa chấm")
    p.submit_fixture(graded, "Đã chấm")
    p.mark(graded, "8", "đối chiếu")
    actual = titles(p.assignment_page(status="PENDING", q="GV50 F33"))
    check(actual == {wait}, f"Lọc Chờ chấm còn {sorted(actual)}.")
    return "Bộ lọc Chờ chấm chỉ trả bài đã có lượt nộp nhưng chưa được chấm."


@test(34)
def filter_completed_assignments(p):
    completed, pending = "GV50 F34-HoanThanh", "GV50 F34-ChuaXong"
    a, b = p.assignment(completed), p.assignment(pending)
    p.submit_fixture(a, "Hoàn thành")
    p.submit_fixture(b, "Chưa xong")
    p.mark(a, "8", "đối chiếu")
    actual = titles(p.assignment_page(status="COMPLETED", q="GV50 F34"))
    check(actual == {completed}, f"Lọc Hoàn thành còn {sorted(actual)}.")
    return "Bộ lọc Hoàn thành chỉ trả bài đã chấm hết, loại bài còn lượt chưa chấm."


def make_partial(p, label, section=None, complete=False):
    a = p.assignment(label, section=section)
    first = p.second if section else p.sv
    other = p.login("qa-sv-06", TEST_PASSWORD, "/sv") if section else p.second
    p.submit_fixture(a, "Nội dung một", first)
    p.submit_fixture(a, "Nội dung hai", other)
    code = "QASV02" if section else "QASV01"
    p.mark(a, "8", "đã chấm", p.pick_submission(a, code))
    if complete:
        p.mark(a, "8", "đã chấm", p.pick_submission(a, "QASV02"))
    if section:
        other.close()
    return a


@test(35)
def filter_section_and_grading_status(p):
    a, a2, b = "GV50 F35-A1", "GV50 F35-A2", "GV50 F35-B1"
    make_partial(p, a)
    make_partial(p, a2, complete=True)
    make_partial(p, b, section=p.b)
    actual = titles(p.assignment_page(sectionId=1, status="GRADING", q="GV50 F35"))
    check(actual == {a}, f"Kết hợp LA2401 + Đang chấm trả {sorted(actual)}.")
    return "Lọc đồng thời LA2401 và Đang chấm chỉ hiện A1 có tiến độ 1/2."


@test(36)
def open_submission_details(p):
    k = p.assignment("GV50 Doc chi tiet")
    p.submit_fixture(k, "Nội dung thử của sinh viên một")
    p.submit_fixture(k, "Nội dung thử của sinh viên hai", p.second)
    sid = p.pick_submission(k, "QASV02")
    page = p.assignment_page(k, selectedSubId=sid)
    body = page.select_one('form[action$="/grade"]')
    main = page.select_one("main") or page
    check(
        body is not None
        and str(sid) in body["action"]
        and contains(main, "Nội dung thử của sinh viên hai")
        and not contains(main, "Nội dung thử của sinh viên một"),
        "Chọn QASV02 nhưng giao diện không hiển thị chính xác nội dung/lượt nộp của sinh viên hai.",
    )
    return "Mở QASV02 trong bài nộp cho thấy đúng lượt và nội dung riêng của sinh viên thứ hai."


@test(37)
def accept_first_submission(p):
    k = p.assignment("GV50 Nop dung han")
    response = p.student_submit(k, "Bài nộp đúng hạn GV50")
    observed = "Đã xác nhận nộp bài (Lần 1, trừ nộp muộn: 0.0%)" in text(response)
    page = p.assignment_page(k)
    check(
        observed and contains(page, "Bài nộp đúng hạn GV50"),
        "Thiếu xác nhận lượt đầu 0% hoặc nội dung bên Giảng viên.",
    )
    return "Nộp trước hạn thành công, xác nhận lần 1 và mức trừ 0%. Giảng viên xem được nội dung."


@test(38)
def accept_submission_within_grace_period(p):
    due = p.date_in_vietnam() - timedelta(minutes=10)
    k = p.assignment("GV50 Nop trong an han", due=due, grace=30)
    response = p.student_submit(k, "Bài nộp trong ân hạn GV50")
    observed = "Đã xác nhận nộp bài (Lần 1, trừ nộp muộn: 0.0%)" in text(response)
    check(
        observed and contains(p.assignment_page(k), "Bài nộp trong ân hạn GV50"),
        "Bài trong ân hạn không được lưu hoặc không có mức trừ 0%.",
    )
    return "Nộp sau hạn 10 phút với ân hạn 30 phút. Hệ thống nhận bài lần 1 và áp dụng mức trừ 0%."


@test(39)
def limit_repeated_submissions(p):
    k = p.assignment("GV50 Gioi han luot", attempts=1)
    p.submit_fixture(k, "Nội dung duy nhất GV50")
    page = area(p.get(p.sv, S, {"selectedId": k}))
    control = page.find("form", action=f"{S}/{k}/submit")
    actual = p.sub_refs(k)
    check(
        control is None and len(actual) == 1,
        f"Sau khi dùng hết lượt, biểu mẫu nộp mới còn: {bool(control)}; số lượt: {len(actual)}.",
    )
    return "Đã nộp một lượt. Giao diện không còn thao tác nộp thêm và giảng viên chỉ thấy một lượt."


@test(40)
def reject_submission_after_cutoff(p):
    now = p.date_in_vietnam()
    k = p.assignment(
        "GV50 Qua cutoff",
        due=now - timedelta(hours=2),
        cutoff=now - timedelta(minutes=2),
    )
    page = area(p.get(p.sv, S, {"selectedId": k}))
    if page.find("form", action=f"{S}/{k}/submit"):
        response = p.student_submit(k, "Bài thử sau mốc đóng cổng")
        msg = text(response)
        check(
            "Đã quá hạn đóng cổng nộp bài" in msg and "Đã xác nhận nộp bài" not in msg,
            "Bài nộp sau cutoff chưa bị chặn bằng thông báo đóng cổng.",
        )
    check(not p.sub_refs(k), "Cổng đã đóng nhưng phát sinh lượt nộp.")
    return "Sau cutoff 2 phút, không tạo thêm lượt nộp. Ứng dụng từ chối thao tác sau mốc đóng cổng."


@test(41)
def grade_on_time_submission(p):
    k = p.assignment("GV50 Cham dung han")
    p.submit_fixture(k, "Bài để chấm")
    result = p.mark(k, "9", "Đạt yêu cầu")
    check(
        "Thực nhận: 9.0" in text(result)
        and contains(p.assignment_page(k), "Đạt yêu cầu"),
        "Lượt đúng hạn không có điểm thực nhận 9,0 và nhận xét khi mở lại.",
    )
    return "Chấm 9,0 cho bài đúng hạn. Lưu và mở lại thấy 9,0 thực nhận cùng nhận xét “Đạt yêu cầu”."


@test(42)
def deduct_late_penalty(p):
    k = p.assignment(
        "GV50 Tru nop muon", due=p.date_in_vietnam() - timedelta(hours=3), grace=15
    )
    submitted = p.submit_fixture(k, "Bài quá ân hạn")
    check(
        "trừ nộp muộn: 10.0%" in text(submitted),
        "Bài mẫu quá ân hạn không nhận mức trừ 10% đã cấu hình.",
    )
    graded = p.mark(k, "9", "Kiểm tra điểm trừ")
    check(
        "Gốc: 9.0 → Thực nhận: 8.1" in text(graded),
        "Ứng dụng không hiển thị 8,1 thực nhận cho điểm gốc 9,0 và mức trừ 10%.",
    )
    return "Lượt nộp muộn bị trừ 10%. Chấm điểm gốc 9,0 cho kết quả thực nhận 8,1."


@test(43)
def update_submission_grade(p):
    k = p.assignment("GV50 Cham lai")
    p.submit_fixture(k, "Mẫu chấm lại")
    p.mark(k, "7", "Nhận xét cũ")
    result = p.mark(k, "8.5", "Đã sửa phần trình bày")
    page = p.assignment_page(k)
    check(
        "Thực nhận: 8.5" in text(result)
        and contains(page, "Đã sửa phần trình bày")
        and len(p.sub_refs(k)) == 1,
        "Chấm lại không lưu đúng điểm/nhận xét hoặc làm thay đổi số lượt nộp.",
    )
    return "Cùng một lượt nộp được cập nhật từ 7,0 lên 8,5 và giữ nhận xét mới, không tạo lượt khác."


@test(44)
def show_partially_graded_assignment(p):
    name = "GV50 Tien do 1-2"
    make_partial(p, name)
    state = status_of(p, name)
    check("Đang chấm (1/2)" in state, f"Tiến độ sau chấm một lượt: {state}.")
    return (
        "Danh sách bài tập chuyển sang Đang chấm (1/2) sau khi lưu lượt chấm đầu tiên."
    )


@test(45)
def complete_grading(p):
    name = "GV50 Tien do 2-2"
    key = make_partial(p, name)
    p.mark(key, "8", "Lượt cuối", p.pick_submission(key, "QASV02"))
    state = status_of(p, name)
    check("Hoàn thành (2/2)" in state, f"Tiến độ sau chấm lượt cuối: {state}.")
    return "Chấm lượt cuối thành công. Danh sách hiển thị Hoàn thành (2/2)."


@test(46)
def show_section_statistics(p):
    title = "GV50 Bao cao tien do"
    k = p.assignment(title)
    p.submit_fixture(k, "Mẫu số 1")
    p.submit_fixture(k, "Mẫu số 2", p.second)
    p.mark(k, "9", "Đã chấm một lượt", p.pick_submission(k, "QASV01"))
    page = area(p.get(p.gv, G + "/stats", {"sectionId": 1}))
    row = row_for(page, title)
    check(
        len(row) >= 8 and row[2:7] == ["3", "2 (67%)", "2", "0", "1/2"],
        f"Dòng thống kê quan sát được: {row}.",
    )
    return "Dòng thống kê bài thử gồm 3 sinh viên, 2 người đã nộp, 2 đúng hạn, 0 nộp trễ và 1 đã chấm; còn 1 người chưa nộp."


@test(47)
def count_distinct_submitters(p):
    title = "GV50 So nguoi nop"
    k = p.assignment(title)
    p.submit_fixture(k, "Lần một")
    p.submit_fixture(k, "Lần hai")
    p.submit_fixture(k, "Sinh viên hai", p.second)
    page = area(p.get(p.gv, G + "/stats", {"sectionId": 1}))
    row = row_for(page, title)
    check(
        len(row) >= 5 and row[4] == "2",
        f"Ba lượt nộp từ hai sinh viên cho dòng thống kê: {row}.",
    )
    return "Hai lượt của một sinh viên và một lượt của sinh viên khác được thống kê thành 2 người đã nộp."


@test(48)
def show_empty_statistics(p):
    page = area(p.get(p.empty_class, G + "/stats", {"sectionId": 5}))
    rows = [row for row in page.select("tbody tr") if len(row.select("td")) >= 8]
    check(
        not rows and page.select_one("tbody td[colspan]") is not None,
        f"Lớp chưa có bài vẫn hiện {len(rows)} dòng hoặc thiếu trạng thái trống.",
    )
    return "Thống kê QA-EMPTY-01 không có dòng bài tập và có hàng thông báo không có dữ liệu."


@test(49)
def export_section_csv(p):
    a, b = "GV50 BTVN-CSV-A", "GV50 BTVN-CSV-B"
    k = p.assignment(a)
    p.assignment(b, section=p.b)
    p.submit_fixture(k, "Mẫu tệp CSV")
    result = p.get(p.gv, G + "/stats/export", {"sectionId": 1, "format": "EXCEL"})
    rows = list(csv.DictReader(io.StringIO(result.content.decode("utf-8-sig"))))
    entry = next((row for row in rows if row.get("Tên bài tập") == a), None)
    check(
        "text/csv" in result.headers.get("Content-Type", "")
        and entry is not None
        and entry["Đã nộp"] == "1"
        and all(row["Mã lớp"] == "LA2401" and row["Tên bài tập"] != b for row in rows),
        "CSV thiếu chỉ số nộp của bài A hoặc có dữ liệu của lớp B.",
    )
    return "Tệp CSV có tiêu đề cột, chỉ chứa lớp LA2401. Bài thử ghi 1 người đã nộp, khớp dữ liệu."


@test(50)
def export_section_pdf(p):
    title = "GV50 BTVN-PDF-A"
    k = p.assignment(title)
    p.submit_fixture(k, "Mẫu PDF đã nộp")
    p.mark(k, "9", "Mẫu ảnh PDF")
    raw = p.get(p.gv, G + "/stats/export", {"sectionId": 1, "format": "PDF"})
    check(
        title in text(raw) and "LA2401" in text(raw),
        "Trang in không hiển thị mã lớp hoặc tên bài thử.",
    )
    source = p.reports / "gv50-pdf-preview.html"
    source.write_bytes(raw.content)
    out = p.reports / "UN-TC-187-test-print.pdf"
    chrome_file(source, [f"--print-to-pdf={out}"])
    content = " ".join(page.extract_text() or "" for page in PdfReader(out).pages)
    compact = "".join(content.split())
    check(
        "".join(title.split()) in compact and "LA2401" in compact and "9.00" in compact,
        "Chrome tạo PDF nhưng nội dung trích xuất không có đủ mã lớp, bài tập và điểm thống kê.",
    )
    return "Chrome lưu và mở được PDF. Trong tệp có LA2401, bài thử và điểm trung bình 9,00."


def save_snapshot(key, response, reports):
    if (
        not response
        or "text/html" not in response.headers.get("Content-Type", "")
        or not CHROME
    ):
        return None
    soup = html(response)
    for field in soup.select('input[type="hidden"]'):
        if field.get("name") == "_csrf":
            field.decompose()
    src = reports / f"{key}-actual.html"
    src.write_text(str(soup), encoding="utf-8")
    path = reports / f"{key}-actual.png"
    chrome_file(src, ["--window-size=1600,1070", f"--screenshot={path}"])
    return path.name if path.is_file() else None


def run_cases(app_jar, cases):
    java_home = os.environ.get("JAVA_HOME")
    executable = "java.exe" if os.name == "nt" else "java"
    java = shutil.which(
        str(Path(java_home) / "bin" / executable) if java_home else executable
    )
    if not java:
        raise RuntimeError(
            "Cần Java trên PATH hoặc đặt JAVA_HOME tới JDK dùng để build."
        )

    app_jar = app_jar.resolve()
    if not app_jar.is_file():
        raise RuntimeError(
            f"Không tìm thấy {app_jar}. Hãy build website theo README hoặc dùng --jar."
        )

    report_root = SUITE / "reports"
    report_root.mkdir(exist_ok=True)
    reports = Path(tempfile.mkdtemp(prefix="run-", dir=report_root))
    print(f"Kết quả lượt chạy: {reports}", flush=True)
    build = hashlib.sha256(app_jar.read_bytes()).hexdigest()[:12]
    server_log = reports / "server.log"
    with tempfile.TemporaryDirectory(prefix="uniportal-cycle-6-") as directory:
        work = Path(directory)
        fixture_jar = work / "uniportal-fixtures.jar"
        seed = make_seed(app_jar, fixture_jar)
        with server_log.open("wb") as log:
            server = subprocess.Popen(
                [
                    java,
                    "-Duser.timezone=Asia/Ho_Chi_Minh",
                    "-Dfile.encoding=UTF-8",
                    "-jar",
                    str(fixture_jar),
                    "--server.address=127.0.0.1",
                    "--server.port=0",
                    "--spring.datasource.url=jdbc:h2:mem:cycle6;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
                    "--spring.datasource.driver-class-name=org.h2.Driver",
                    "--spring.datasource.username=sa",
                    "--spring.datasource.password=",
                    "--spring.jpa.hibernate.ddl-auto=create",
                ],
                cwd=work,
                stdout=log,
                stderr=subprocess.STDOUT,
            )
            try:
                portal = Portal(wait_for_app(server, server_log), seed, reports)
                results = [
                    execute_case(portal, key, action) for key, action in cases.items()
                ]
            finally:
                if server.poll() is None:
                    server.terminate()
                    try:
                        server.wait(timeout=10)
                    except subprocess.TimeoutExpired:
                        server.kill()
                        server.wait()

    summary = Counter(row["status"] for row in results)
    (reports / "results.json").write_text(
        json.dumps(
            {
                "cycle": "UN-CY-6",
                "environment": "UniPortal cục bộ với dữ liệu thử H2",
                "build": build,
                "results": results,
            },
            ensure_ascii=False,
            indent=2,
        )
        + "\n",
        encoding="utf-8",
    )
    print(
        f"Tổng {len(results)} ca | {summary['Passed']} Passed | "
        f"{summary['Failed']} Failed | {summary['Blocked']} Blocked",
        flush=True,
    )
    return int(summary["Passed"] != len(results))


def execute_case(portal, key, action):
    portal.last_response = None
    evidence = None
    try:
        observed = action(portal)
        status = "Passed"
    except CheckFailed as error:
        status = "Failed"
        observed = str(error)
        try:
            evidence = save_snapshot(key, portal.last_response, portal.reports)
        except (OSError, subprocess.SubprocessError) as snapshot_error:
            print(f"Ảnh {key}: {snapshot_error}", file=sys.stderr)
    except Exception as error:
        status = "Blocked"
        observed = f"Chưa đủ điều kiện để kết luận: {type(error).__name__}: {error}"
        with (portal.reports / "diagnostics.log").open("a", encoding="utf-8") as log:
            log.write(key + "\n" + traceback.format_exc() + "\n")

    print(f"{key} {status} {observed}", flush=True)
    return {"key": key, "status": status, "observed": observed, "evidence": evidence}


def main():
    cases = {f"UN-TC-{number + 137}": action for number, action in CASES.items()}
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--case",
        choices=cases,
        metavar="UN-TC-###",
        help="Chạy một mã ca từ UN-TC-138 tới UN-TC-187.",
    )
    parser.add_argument(
        "--jar",
        type=Path,
        default=DEFAULT_JAR,
        help="Đường dẫn tới JAR UniPortal đã build (mặc định: website/target).",
    )
    args = parser.parse_args()
    if args.case:
        cases = {args.case: cases[args.case]}
    try:
        return run_cases(args.jar, cases)
    except (RuntimeError, OSError, KeyError, ValueError, AssertionError) as error:
        print(f"Không chạy được bộ test: {error}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
