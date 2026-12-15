"""HTTP helpers for the seeded, disposable UniPortal test environment."""

import os
import re
from datetime import datetime, timedelta, timezone
from urllib.parse import urlsplit
from uuid import uuid4

import requests
from bs4 import BeautifulSoup


ASSIGNMENTS = "/gv/assignments"
STUDENT_ASSIGNMENTS = "/sv/assignments"
TEST_PASSWORD = "123456"  # Fixture password reset by the app's seed loader.


def html(response):
    return BeautifulSoup(response.content, "html.parser")


def text(response):
    return html(response).get_text(" ", strip=True)


class TestPortal:
    __test__ = False

    def __init__(self, base_url, seed):
        parsed = urlsplit(base_url)
        if parsed.scheme != "http" or parsed.hostname != "127.0.0.1":
            raise ValueError("Run these cases with run_local.py on a fresh local H2 database.")
        self.base_url = base_url.rstrip("/")
        self.seed = seed
        self.active_term = next(term["id"] for term in seed["semesters"] if term["active"])
        self.lecturer = next(user for user in seed["lecturers"] if user["code"] == "GV001")
        self.sections = [
            section for section in seed["course_sections"]
            if section["lecturer_id"] == self.lecturer["id"] and section["semester_id"] == self.active_term
        ]
        self.registrations = [item for item in seed["enrollments"] if item["status"] == "REGISTERED"]
        self.section = next(
            section for section in self.sections
            if any(item["section_id"] == section["id"] for item in self.registrations)
        )
        self.enrollment = next(
            item for item in self.registrations if item["section_id"] == self.section["id"]
        )
        self.student = next(student for student in seed["students"] if student["id"] == self.enrollment["student_id"])
        self.roster_path = f"/gv/classes/{self.section['id']}"
        self.grades_path = f"{self.roster_path}/grades"
        self.gv = self.login(self.username(self.lecturer), TEST_PASSWORD, "/gv")
        self.sv = self.login(self.username(self.student), TEST_PASSWORD, "/sv")

    def username(self, person):
        return next(user["username"] for user in self.seed["users"] if user["id"] == person["user_id"])

    def get(self, session, path, params=None):
        response = session.get(self.base_url + path, params=params, timeout=15)
        response.raise_for_status()
        return response

    def post(self, session, form_page, path, data):
        csrf = html(self.get(session, form_page)).select_one('input[name="_csrf"]')
        assert csrf is not None, f"Missing form token on {form_page}"
        response = session.post(
            self.base_url + path,
            data={"_csrf": csrf["value"], **data},
            headers={"Referer": self.base_url + form_page},
            timeout=15,
        )
        response.raise_for_status()
        return response

    def login(self, username, password, expected_path):
        session = requests.Session()
        session.trust_env = False
        result = self.post(session, "/login", "/login", {"username": username, "password": password})
        assert urlsplit(result.url).path == expected_path, f"Seed account did not reach {expected_path}"
        return session

    @staticmethod
    def date_in_vietnam():
        return datetime.now(timezone(timedelta(hours=7))).replace(tzinfo=None)

    def create_assignment(self, label, *, section=None, due=None, grace=15, attempts=3, penalty=10):
        title = f"QA-{uuid4().hex[:7]} {label}"
        section = self.section if section is None else section
        due = due if due is not None else self.date_in_vietnam() + timedelta(days=1)
        result = self.post(self.gv, ASSIGNMENTS, f"{ASSIGNMENTS}/create", {
            "sectionId": section["id"],
            "title": title,
            "description": "Disposable UniPortal test assignment.",
            "dueDate": due.isoformat(timespec="minutes"),
            "gracePeriodMinutes": grace,
            "maxAttempts": attempts,
            "penaltyPercentPerUnit": penalty,
            "penaltyUnit": "DAY",
        })
        assert "Đã giao bài tập" in text(result)
        edit = self.assignment_edit_button(title)
        assignment_id = edit.get("data-id")
        if not assignment_id:
            delete = edit.find_parent("tr").find("form", action=re.compile(r"/gv/assignments/\d+/delete"))
            assert delete is not None, "Assignment row lacks an ID"
            assignment_id = delete["action"].split("/")[-2]
        return int(assignment_id), title

    def assignment_edit_button(self, title):
        edit = html(self.get(self.gv, ASSIGNMENTS, {"q": title})).find(attrs={"data-title": title})
        assert edit is not None, f"No edit button for {title}"
        return edit

    def submit(self, assignment_id, content):
        return self.post(
            self.sv,
            f"{STUDENT_ASSIGNMENTS}?selectedId={assignment_id}",
            f"{STUDENT_ASSIGNMENTS}/{assignment_id}/submit",
            {"content": content},
        )

    def grade_submission(self, assignment_id, raw_score, feedback):
        path = f"{ASSIGNMENTS}?selectedAssignmentId={assignment_id}"
        form = html(self.get(self.gv, path)).find("form", action=re.compile(r"^/gv/assignments/submissions/\d+/grade$"))
        assert form is not None, "No grading form for the test submission"
        return self.post(self.gv, path, form["action"], {"rawScore": raw_score, "feedback": feedback})

    def course_grade_fields(self):
        page = html(self.get(self.gv, self.grades_path))
        fields = page.select('input[name^="mid_"], input[name^="fin_"]')
        return {field["name"]: field.get("value", "") for field in fields}

    def save_course_grades(self, midterm, final):
        fields = self.course_grade_fields()
        middle, last = self.course_grade_keys()
        assert middle in fields and last in fields, "Seed student is missing from the grade form"
        fields.update({middle: str(midterm), last: str(final)})
        return self.post(self.gv, self.grades_path, self.grades_path, fields)

    def course_grade_keys(self):
        return f"mid_{self.enrollment['id']}", f"fin_{self.enrollment['id']}"

    def course_grades(self):
        fields = self.course_grade_fields()
        return tuple(float(fields[key]) if fields[key] else None for key in self.course_grade_keys())


def chrome_locations():
    """Return the Windows paths if Chrome is outside PATH."""
    for key in ("ProgramFiles", "ProgramFiles(x86)", "LOCALAPPDATA"):
        if os.environ.get(key):
            yield os.path.join(os.environ[key], "Google", "Chrome", "Application", "chrome.exe")
