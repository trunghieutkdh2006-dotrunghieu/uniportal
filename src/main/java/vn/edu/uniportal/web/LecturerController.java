package vn.edu.uniportal.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.uniportal.domain.*;
import vn.edu.uniportal.repo.*;
import vn.edu.uniportal.service.AccountService;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.uniportal.service.AvatarStorageService;
import vn.edu.uniportal.service.BusinessException;
import vn.edu.uniportal.service.CurrentUserService;
import vn.edu.uniportal.web.ui.DayGroup;
import vn.edu.uniportal.web.ui.Fields;
import vn.edu.uniportal.web.ui.KV;

import java.security.Principal;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Controller
@RequestMapping("/gv")
public class LecturerController {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final CurrentUserService current;
    private final AccountService accounts;
    private final AvatarStorageService avatars = new AvatarStorageService();
    private final SemesterRepository semesters;
    private final CourseSectionRepository sections;
    private final EnrollmentRepository enrollments;
    private final LecturerRepository lecturers;

    public LecturerController(CurrentUserService current, AccountService accounts, SemesterRepository semesters,
            CourseSectionRepository sections, EnrollmentRepository enrollments,
            LecturerRepository lecturers) {
        this.current = current;
        this.accounts = accounts;
        this.semesters = semesters;
        this.sections = sections;
        this.enrollments = enrollments;
        this.lecturers = lecturers;
    }

    private Semester active() {
        return semesters.findFirstByActiveTrue().orElse(null);
    }

    @ModelAttribute("notes")
    public List<KV> lecturerNotes(Principal p) {

        if (p == null) return List.of();

        Lecturer gv = current.lecturer(p);
        Semester s = active();

        if (gv == null || s == null) {
            return List.of();
        }

        List<KV> list = new ArrayList<>();

        for (CourseSection sec :
                sections.findBySemesterAndLecturerOrderByDayOfWeekAscStartPeriodAsc(s, gv)) {

            long count = enrollments.countBySectionAndStatus(
                    sec,
                    EnrollmentStatus.REGISTERED
            );

            if (sec.getCapacity() > 0 &&
                count >= Math.ceil(sec.getCapacity() * 0.9)) {

                list.add(new KV(
                        "Cảnh báo sĩ số",
                        "Lớp " + sec.getCode()
                        + " của bạn sắp đầy ("
                        + count + "/"
                        + sec.getCapacity() + " SV)."
                ));
            }
        }

        List<Enrollment> all = new ArrayList<>();

        all.addAll(enrollments.findByLecturer(
                gv,
                EnrollmentStatus.REGISTERED,
                s
        ));

        all.addAll(enrollments.findByLecturer(
                gv,
                EnrollmentStatus.CANCELLED,
                s
        ));

        all.sort((a, b) -> {

            if (a.getRegisteredAt() == null &&
                b.getRegisteredAt() == null) return 0;

            if (a.getRegisteredAt() == null) return 1;

            if (b.getRegisteredAt() == null) return -1;

            return b.getRegisteredAt()
                    .compareTo(a.getRegisteredAt());
        });

        for (Enrollment e : all) {

            String svName = e.getStudent().getFullName()
                    + " (" + e.getStudent().getCode() + ")";

            String secCode = e.getSection().getCode();

            String time = e.getRegisteredAt() != null
                    ? e.getRegisteredAt().format(DT)
                    : "Mới cập nhật";

            if (e.getStatus() == EnrollmentStatus.CANCELLED) {

                list.add(new KV(
                        time,
                        "Sinh viên " + svName
                        + " đã hủy lớp " + secCode + "."
                ));

            } else {

                list.add(new KV(
                        time,
                        "Sinh viên " + svName
                        + " đã đăng ký lớp " + secCode + "."
                ));
            }
        }

        return list;
    }

    @ModelAttribute("hasNotes")
    public boolean hasNotes(Principal p, jakarta.servlet.http.HttpSession session) {
        int currentCount = lecturerNotes(p).size();
        Integer seenCount = (Integer) session.getAttribute("gvSeenNotesCount");
        return currentCount > (seenCount != null ? seenCount : 0);
    }

    @GetMapping("/notifications/mark-read")
    @ResponseBody
    public String markNotesAsRead(Principal p, jakarta.servlet.http.HttpSession session) {
        session.setAttribute("gvSeenNotesCount", lecturerNotes(p).size());
        return "ok";
    }

    private List<CourseSection> mySections(Lecturer l, Semester sem) {
        if (sem == null)
            return List.of();
        return sections.findBySemesterAndLecturerOrderByDayOfWeekAscStartPeriodAsc(sem, l);
    }

    /** Lớp học phần phải thuộc giảng viên đang đăng nhập. */
    private CourseSection own(Lecturer l, Long id) {
        CourseSection cs = sections.findById(id)
                .orElseThrow(() -> new BusinessException("Lớp học phần không tồn tại."));
        if (cs.getLecturer() == null || !cs.getLecturer().getId().equals(l.getId())) {
            throw new BusinessException("Bạn không phụ trách lớp học phần này.");
        }
        return cs;
    }

    private Map<CourseSection, Long> statsOf(List<CourseSection> list) {
        Map<CourseSection, Long> out = new LinkedHashMap<>();
        for (CourseSection cs : list) {
            out.put(cs, enrollments.countBySectionAndStatus(cs, EnrollmentStatus.REGISTERED));
        }
        return out;
    }

    private static Double score(String raw, String label) {
        if (raw == null || raw.isBlank())
            return null;
        try {
            double d = Double.parseDouble(raw.trim().replace(',', '.'));
            if (d < 0 || d > 10)
                throw new BusinessException(label + " phải nằm trong khoảng 0 - 10.");
            return d;
        } catch (NumberFormatException e) {
            throw new BusinessException(label + " không hợp lệ.");
        }
    }

    @GetMapping("")
    public String home(Principal p, Model m) {
        Lecturer l = current.lecturer(p);
        Semester sem = active();
        List<CourseSection> list = mySections(l, sem);
        Map<CourseSection, Long> stats = statsOf(list);
        long total = stats.values().stream().mapToLong(Long::longValue).sum();
        m.addAttribute("active", "home");
        m.addAttribute("pageTitle", "Tổng quan");
        m.addAttribute("lecturer", l);
        m.addAttribute("semester", sem);
        m.addAttribute("stats", stats);
        m.addAttribute("totalStudents", total);
        m.addAttribute("today", list);
        return "lecturer/home";
    }

    @GetMapping("/classes")
    public String classes(Principal p, Model m) {
        Lecturer l = current.lecturer(p);
        Semester sem = active();
        m.addAttribute("active", "classes");
        m.addAttribute("pageTitle", "Lớp học phần");
        m.addAttribute("semester", sem);
        m.addAttribute("stats", statsOf(mySections(l, sem)));
        return "lecturer/classes";
    }

    @GetMapping("/classes/{id:\\d+}")
    public String roster(@PathVariable Long id, Principal p, Model m) {
        Lecturer l = current.lecturer(p);
        CourseSection cs = own(l, id);
        m.addAttribute("active", "classes");
        m.addAttribute("pageTitle", cs.getCode());
        m.addAttribute("section", cs);
        m.addAttribute("count", enrollments.countBySectionAndStatus(cs, EnrollmentStatus.REGISTERED));
        m.addAttribute("roster", enrollments.findRoster(cs, EnrollmentStatus.REGISTERED));
        return "lecturer/roster";
    }

    @GetMapping("/classes/{id:\\d+}/grades")
    public String gradesForm(@PathVariable Long id, Principal p, Model m) {
        Lecturer l = current.lecturer(p);
        CourseSection cs = own(l, id);
        m.addAttribute("active", "classes");
        m.addAttribute("pageTitle", "Nhập điểm " + cs.getCode());
        m.addAttribute("section", cs);
        m.addAttribute("roster", enrollments.findRoster(cs, EnrollmentStatus.REGISTERED));
        return "lecturer/grades";
    }

    @PostMapping("/classes/{id:\\d+}/grades")
    public String saveGrades(@PathVariable Long id, @RequestParam Map<String, String> params,
            Principal p, RedirectAttributes ra) {
        Lecturer l = current.lecturer(p);
        CourseSection cs = own(l, id);
        for (Enrollment e : enrollments.findRoster(cs, EnrollmentStatus.REGISTERED)) {
            Double mid = score(params.get("mid_" + e.getId()), "Điểm giữa kỳ");
            Double fin = score(params.get("fin_" + e.getId()), "Điểm cuối kỳ");
            e.setMidterm(mid);
            e.setFinalScore(fin);
            enrollments.save(e);
        }
        ra.addFlashAttribute("msg", "Đã lưu điểm lớp " + cs.getCode() + ".");
        return "redirect:/gv/classes/" + id + "/grades";
    }

    @GetMapping("/students")
    public String students(@RequestParam(required = false) String q, Principal p, Model m) {
        Lecturer l = current.lecturer(p);
        Semester sem = active();
        List<Enrollment> items = sem == null ? List.of()
                : enrollments.findByLecturer(l, EnrollmentStatus.REGISTERED, sem).stream()
                        .filter(e -> Fields.matches(q, e.getStudent().getCode(), e.getStudent().getFullName(),
                                e.getSection().getCode()))
                        .toList();
        m.addAttribute("active", "students");
        m.addAttribute("pageTitle", "Danh sách sinh viên");
        m.addAttribute("semester", sem);
        m.addAttribute("items", items);
        m.addAttribute("q", q == null ? "" : q);
        return "lecturer/students";
    }

    @GetMapping("/schedule")
    public String schedule(Principal p, Model m) {
        Lecturer l = current.lecturer(p);
        Semester sem = active();
        List<CourseSection> list = mySections(l, sem);
        m.addAttribute("active", "schedule");
        m.addAttribute("pageTitle", "Lịch giảng dạy");
        m.addAttribute("semester", sem);
        m.addAttribute("days", DayGroup.group(list, cs -> cs));
        return "lecturer/schedule";
    }

    @GetMapping("/notifications")
    public String notifications(Principal p, Model m) {
        Lecturer l = current.lecturer(p);
        Semester sem = active();
        List<KV> notes = new ArrayList<>();
        if (sem != null) {
            for (Enrollment e : enrollments.findByLecturer(l, EnrollmentStatus.REGISTERED, sem)) {
                notes.add(new KV(e.getRegisteredAt().format(DT), "Sinh viên " + e.getStudent().getCode()
                        + " - " + e.getStudent().getFullName() + " đã đăng ký lớp " + e.getSection().getCode() + "."));
            }
        }
        m.addAttribute("active", "notifications");
        m.addAttribute("pageTitle", "Thông báo");
        m.addAttribute("notes", notes);
        return "lecturer/notifications";
    }

    @GetMapping("/profile")
    public String profile(Principal p, Model m) {
        m.addAttribute("active", "profile");
        m.addAttribute("pageTitle", "Hồ sơ cá nhân");
        m.addAttribute("lecturer", current.lecturer(p));
        return "lecturer/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@RequestParam(required = false) String email,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) MultipartFile avatar,
            Principal p, RedirectAttributes ra) {

        Lecturer l = current.lecturer(p);

        String url = avatars.store(avatar);

        if (url != null) {
            l.getUser().setAvatarUrl(url);
        }

        accounts.updateContact(l.getUser(), email, phone);
        l.setEmail(AccountService.blankToNull(email));
        l.setPhone(AccountService.blankToNull(phone));
        lecturers.save(l);
        ra.addFlashAttribute("msg", "Đã cập nhật thông tin cá nhân.");
        return "redirect:/gv/profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@RequestParam(required = false) String currentPassword,
            @RequestParam(required = false) String newPassword,
            @RequestParam(required = false) String confirmPassword,
            Principal p, RedirectAttributes ra) {
        accounts.changePassword(current.user(p), currentPassword, newPassword, confirmPassword);
        ra.addFlashAttribute("msg", "Đã đổi mật khẩu thành công.");
        return "redirect:/gv/profile";
    }

    @GetMapping("/grades")
    public String gradesShortcut() {
        return "redirect:/gv/classes";
    }
}
