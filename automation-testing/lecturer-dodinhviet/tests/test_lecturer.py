"""Jira cycle UN-CY-3, one Pytest case per Jira key."""

import csv
import io
import os
from datetime import timedelta
import shutil
import subprocess
from uuid import uuid4

from pypdf import PdfReader
import pytest

from portal_http import ASSIGNMENTS, STUDENT_ASSIGNMENTS, TEST_PASSWORD, chrome_locations, html, text


def test_UN_TC_71_lecturer_classes_and_roster(portal):
    classes = html(portal.get(portal.gv, "/gv/classes"))
    assert classes.select_one(f'a[href="{portal.roster_path}"]') is not None
    roster = text(portal.get(portal.gv, portal.roster_path))
    assert portal.section["code"] in roster
    assert portal.student["code"] in roster


def test_UN_TC_72_create_assignment_and_submit_on_time(portal):
    assignment_id, title = portal.create_assignment("Nop dung han")
    assert title in text(portal.get(portal.sv, STUDENT_ASSIGNMENTS, {"selectedId": assignment_id}))
    submitted = text(portal.submit(assignment_id, "Bai nop dung han"))
    assert "Đã xác nhận nộp bài (Lần 1, trừ nộp muộn: 0.0%)" in submitted
    assert "Bai nop dung han" in text(portal.get(portal.sv, STUDENT_ASSIGNMENTS, {"selectedId": assignment_id}))


def test_UN_TC_73_grade_and_export_pdf(portal, tmp_path):
    assignment_id, title = portal.create_assignment("Cham diem va PDF")
    assert "Đã xác nhận nộp bài" in text(portal.submit(assignment_id, "Bai kiem tra PDF"))
    result = text(portal.grade_submission(assignment_id, "9", "Hoàn thành tốt"))
    assert "Đã chấm điểm (Gốc: 9.0 → Thực nhận: 9.0)" in result
    assert "Hoàn thành tốt" in result

    preview = portal.get(portal.gv, f"{ASSIGNMENTS}/stats/export", {
        "format": "PDF", "sectionId": portal.section["id"],
    })
    assert title in text(preview)
    assert "Lưu thành PDF / In" in text(preview)

    chrome = os.environ.get("UNIPORTAL_CHROME") or next(
        (candidate for candidate in ("google-chrome", "chromium", "chrome", *chrome_locations())
         if shutil.which(candidate)),
        None,
    )
    if not chrome:
        pytest.skip("Đã chấm điểm và mở bản in. Cần Chrome để xác minh tệp PDF.")

    page, pdf = tmp_path / "bao-cao.html", tmp_path / "bao-cao.pdf"
    page.write_bytes(preview.content)
    subprocess.run([
        chrome, "--headless", "--disable-gpu", "--disable-background-networking",
        "--no-pdf-header-footer", "--timeout=5000",
        f"--user-data-dir={tmp_path / 'chrome-profile'}", f"--print-to-pdf={pdf}", page.as_uri(),
    ], check=True, timeout=35, capture_output=True)
    with pdf.open("rb") as stream:
        extracted = " ".join((page.extract_text() or "") for page in PdfReader(stream).pages)
    assert "".join(title.split()) in "".join(extracted.split())
    assert "9.00" in extracted


def test_UN_TC_74_save_valid_grades(portal):
    result = text(portal.save_course_grades(8, 9))
    assert "Đã lưu điểm lớp" in result
    assert portal.course_grades() == (8.0, 9.0)


def test_UN_TC_75_reject_out_of_range_grades(portal):
    assert "Đã lưu điểm lớp" in text(portal.save_course_grades(8, 9))
    for invalid in (12.5, -1):
        result = text(portal.save_course_grades(8, invalid))
        assert "0 - 10" in result, f"Thiếu thông báo cho điểm {invalid}"
        assert "Đã lưu điểm lớp" not in result
        assert portal.course_grades() == (8.0, 9.0)


def test_UN_TC_76_import_grades_from_excel(portal):
    grades = html(portal.get(portal.gv, portal.grades_path))
    excel_controls = grades.select('input[type="file"][accept*="xlsx"], input[type="file"][accept*="spreadsheet"]')
    if not excel_controls:
        pytest.skip("Blocked: bản hiện tại chưa có trường nhập bảng điểm Excel (.xlsx).")
    pytest.fail("Đã xuất hiện trường nhập Excel. Cần cập nhật ca tự động để nhập và đối chiếu dữ liệu.")


def test_UN_TC_77_lecturer_home_totals(portal):
    home = html(portal.get(portal.gv, "/gv"))
    expected_ids = {section["id"] for section in portal.sections}
    expected_count = sum(item["section_id"] in expected_ids for item in portal.registrations)
    assert all(section["code"] in home.get_text(" ", strip=True) for section in portal.sections)
    # The classes and students counters are siblings of their labels in the summary cards.
    for label, count in (("Lớp học phần phụ trách", len(expected_ids)), ("Tổng sinh viên", expected_count)):
        node = home.find(string=lambda value: value and value.strip() == label)
        assert node is not None, f"Thiếu chỉ số {label}"
        assert str(count) in node.parent.parent.get_text(" ", strip=True).split()


def test_UN_TC_78_weekly_teaching_schedule(portal):
    schedule = text(portal.get(portal.gv, "/gv/schedule"))
    assert "Lịch giảng dạy" in schedule
    assert all(section["code"] in schedule and section["room"] in schedule for section in portal.sections)
    for section in portal.sections:
        assert f"Tiết {section['start_period']}-{section['end_period']} · {section['room']}" in schedule


def test_UN_TC_79_students_filter(portal):
    def student_codes(response):
        return {cell.get_text(strip=True) for cell in html(response).select("main tbody tr td:first-child")}

    own_sections = {section["id"] for section in portal.sections}
    expected_ids = {row["student_id"] for row in portal.registrations if row["section_id"] in own_sections}
    assert student_codes(portal.get(portal.gv, "/gv/students")) == {
        student["code"] for student in portal.seed["students"] if student["id"] in expected_ids
    }
    student_code = portal.student["code"]
    filtered = portal.get(portal.gv, "/gv/students", {"q": student_code})
    assert student_codes(filtered) == {student_code}


def test_UN_TC_80_lecturer_only_sees_assigned_rosters_and_grades(portal):
    owned_by_other = next(
        section for section in portal.seed["course_sections"]
        if section["semester_id"] == portal.active_term
        and section["lecturer_id"] not in (None, portal.lecturer["id"])
    )
    for suffix in ("", "/grades"):
        result = portal.gv.get(
            f"{portal.base_url}/gv/classes/{owned_by_other['id']}{suffix}",
            headers={"Referer": f"{portal.base_url}/gv/classes"},
            timeout=15,
        )
        assert result.status_code == 403 or "Bạn không phụ trách lớp học phần này" in text(result)


def test_UN_TC_81_assignment_penalty_and_attempt_configuration(portal):
    _, title = portal.create_assignment("Chinh sach bai tap", grace=30, attempts=3, penalty=10)
    edit = portal.assignment_edit_button(title)
    assert edit["data-grace"] == "30"
    assert edit["data-attempts"] == "3"
    assert float(edit["data-penalty"]) == 10.0


def test_UN_TC_82_late_submission_penalty(portal):
    due = portal.date_in_vietnam() - timedelta(hours=3)
    assignment_id, _ = portal.create_assignment("Nop tre", due=due, grace=15)
    result = text(portal.submit(assignment_id, "Bai nop sau an han"))
    assert "Đã xác nhận nộp bài" in result
    assert "trừ nộp muộn: 10.0%" in result
    graded = text(portal.grade_submission(assignment_id, "9", "Kiểm tra trừ nộp muộn"))
    assert "Gốc: 9.0 → Thực nhận: 8.1" in graded


def test_UN_TC_83_extend_deadline_for_one_student(portal):
    assignments = html(portal.get(portal.gv, ASSIGNMENTS))
    action = next(
        (element for element in assignments.select("a, button")
         if "gia hạn" in element.get_text(" ", strip=True).lower()),
        None,
    )
    if action is None:
        pytest.skip("Blocked: giao diện Giảng viên chưa có thao tác gia hạn cho từng sinh viên.")
    pytest.fail("Đã xuất hiện thao tác gia hạn. Cần cập nhật ca tự động để kiểm tra nộp trong khoảng gia hạn.")


def test_UN_TC_84_download_scoped_assignment_csv(portal):
    assignment_id, title = portal.create_assignment("Bao cao CSV")
    assert "Đã xác nhận nộp bài" in text(portal.submit(assignment_id, "Bai kiem tra CSV"))
    assert "Đã chấm điểm" in text(portal.grade_submission(assignment_id, "9", "Dữ liệu CSV"))
    result = portal.get(portal.gv, f"{ASSIGNMENTS}/stats/export", {
        "format": "EXCEL", "sectionId": portal.section["id"],
    })
    assert "text/csv" in result.headers["Content-Type"]
    assert ".csv" in result.headers["Content-Disposition"]
    rows = list(csv.DictReader(io.StringIO(result.content.decode("utf-8-sig"))))
    assert all(row["Mã lớp"] == portal.section["code"] for row in rows)
    row = next(row for row in rows if row["Tên bài tập"] == title)
    assert row["Đã nộp"] == "1"
    assert row["Đúng hạn"] == "1"
    assert row["Đã chấm"] == "1"
    assert row["Điểm TB"] == "9.00"


def test_UN_TC_85_notifications_and_change_seed_password(portal):
    assert "Thông báo" in text(portal.get(portal.gv, "/gv/notifications"))
    seed_lecturer = next(lecturer for lecturer in portal.seed["lecturers"] if lecturer["id"] != portal.lecturer["id"])
    username = portal.username(seed_lecturer)
    session = portal.login(username, TEST_PASSWORD, "/gv")
    password = f"QA-test-{uuid4().hex}"

    def change(current, new):
        return portal.post(session, "/gv/profile", "/gv/profile/password", {
            "currentPassword": current, "newPassword": new, "confirmPassword": new,
        })

    assert "Đã đổi mật khẩu thành công" in text(change(TEST_PASSWORD, password))
    try:
        portal.login(username, password, "/gv").close()
    finally:
        assert "Đã đổi mật khẩu thành công" in text(change(password, TEST_PASSWORD))
        session.close()


def test_UN_TC_86_filter_assignments_by_class_and_status(portal):
    pending_id, pending = portal.create_assignment("Cho cham lop A")
    assert "Đã xác nhận nộp bài" in text(portal.submit(pending_id, "Bai cho cham"))
    second_class = next(section for section in portal.sections if section["id"] != portal.section["id"])
    _, other_class = portal.create_assignment("Bai lop B", section=second_class)
    graded_id, graded = portal.create_assignment("Da cham lop A")
    assert "Đã xác nhận nộp bài" in text(portal.submit(graded_id, "Bai da cham"))
    assert "Đã chấm điểm" in text(portal.grade_submission(graded_id, "8", "Đã chấm"))
    page = text(portal.get(portal.gv, ASSIGNMENTS, {"sectionId": portal.section["id"], "status": "PENDING"}))
    assert pending in page
    assert other_class not in page
    assert graded not in page


def test_UN_TC_87_edit_assignment_title_and_due_date(portal):
    initial_due = portal.date_in_vietnam() + timedelta(days=1)
    assignment_id, title = portal.create_assignment("Sua bai tap", due=initial_due)
    updated, due = title + " bo sung", (initial_due + timedelta(days=1)).isoformat(timespec="minutes")
    saved = portal.post(portal.gv, ASSIGNMENTS, f"{ASSIGNMENTS}/{assignment_id}/edit", {
        "sectionId": portal.section["id"], "title": updated, "dueDate": due,
    })
    assert "Đã cập nhật bài tập" in text(saved)
    edit = portal.assignment_edit_button(updated)
    assert edit["data-due"].startswith(due)


def test_UN_TC_88_delete_only_the_created_draft(portal):
    assignment_id, draft = portal.create_assignment("Bai nhap A")
    _, control = portal.create_assignment("Bai doi chieu B")
    deleted = portal.post(portal.gv, ASSIGNMENTS, f"{ASSIGNMENTS}/{assignment_id}/delete", {})
    assert "Đã xóa bài tập" in text(deleted)
    page = text(portal.get(portal.gv, ASSIGNMENTS))
    assert draft not in page
    assert control in page


def test_UN_TC_89_limit_submissions_to_one_attempt(portal):
    assignment_id, _ = portal.create_assignment("Toi da mot lan", attempts=1)
    assert "Đã xác nhận nộp bài" in text(portal.submit(assignment_id, "Bai nop lan mot"))
    denied = text(portal.submit(assignment_id, "Bai nop lan hai"))
    assert "đã sử dụng hết 1 lần nộp" in denied
    grader = text(portal.get(portal.gv, ASSIGNMENTS, {"selectedAssignmentId": assignment_id}))
    assert "Bai nop lan mot" in grader
    assert "Bai nop lan hai" not in grader


def test_UN_TC_90_accept_grade_boundary_values(portal):
    assert "Đã lưu điểm lớp" in text(portal.save_course_grades(0, 10))
    assert portal.course_grades() == (0.0, 10.0)
