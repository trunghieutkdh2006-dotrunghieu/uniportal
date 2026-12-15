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
import vn.edu.uniportal.service.EnrollmentService;
import vn.edu.uniportal.web.ui.DayGroup;
import vn.edu.uniportal.web.ui.Fields;
import vn.edu.uniportal.web.ui.KV;

import java.security.Principal;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/sv")
public class StudentController {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final CurrentUserService current;
    private final EnrollmentService service;
    private final AccountService accounts;
    private final AvatarStorageService avatars = new AvatarStorageService();
    private final SemesterRepository semesters;
    private final CourseSectionRepository sections;
    private final EnrollmentRepository enrollments;
    private final FacultyRepository faculties;
    private final StudentRepository students;

    public StudentController(CurrentUserService current, EnrollmentService service, AccountService accounts,
            SemesterRepository semesters, CourseSectionRepository sections,
            EnrollmentRepository enrollments, FacultyRepository faculties,
            StudentRepository students) {
        this.current = current;
        this.service = service;
        this.accounts = accounts;
        this.semesters = semesters;
        this.sections = sections;
        this.enrollments = enrollments;
        this.faculties = faculties;
        this.students = students;
    }

    private Semester active() {
        return semesters.findFirstByActiveTrue().orElse(null);
    }

    @ModelAttribute("notes")
    public List<KV> globalNotes(Principal p) {

        if (p == null) return List.of();

        Student s = current.student(p);

        if (s == null) return List.of();

        List<KV> list = new ArrayList<>();

        Semester active =
                semesters.findFirstByActiveTrue().orElse(null);

        if (active != null && active.getRegEnd() != null) {

            java.time.LocalDate endDate =
                    java.time.LocalDate.from(active.getRegEnd());

            long daysLeft =
                    java.time.temporal.ChronoUnit.DAYS.between(
                            java.time.LocalDate.now(),
                            endDate
                    );

            if (daysLeft >= 0 && daysLeft <= 3) {

                list.add(new KV(
                        "Nhắc nhở hạn ĐK",
                        "Học kỳ " + active.getCode()
                        + " chỉ còn " + daysLeft
                        + " ngày để đăng ký học phần."
                ));
            }
        }

        for (Enrollment e : enrollments.findHistory(s)) {

            String code = e.getSection().getCode();

            String time = e.getRegisteredAt() != null
                    ? e.getRegisteredAt().format(DT)
                    : "Mới cập nhật";

            if (e.getStatus() == EnrollmentStatus.CANCELLED) {

                list.add(new KV(
                        time,
                        "Bạn đã hủy đăng ký lớp " + code + "."
                ));

            } else {

                list.add(new KV(
                        time,
                        "Bạn đã đăng ký lớp " + code
                        + " (" + e.getSection().getSubject().getName()
                        + ")."
                ));
            }

            if (e.getTotal() != null) {

                list.add(new KV(
                        "Điểm mới",
                        "Đã có điểm học phần "
                        + e.getSection().getSubject().getName()
                        + ": " + e.getTotal()
                        + " (" + e.getLetter() + ")."
                ));
            }
        }

        return list;
    }

    @ModelAttribute("hasNotes")
    public boolean hasNotes(Principal p, jakarta.servlet.http.HttpSession session) {
        int currentCount = globalNotes(p).size();
        Integer seenCount = (Integer) session.getAttribute("seenNotesCount");
        return currentCount > (seenCount != null ? seenCount : 0);
    }

    @GetMapping("/notifications/mark-read")
    @ResponseBody
    public String markNotesAsRead(Principal p, jakarta.servlet.http.HttpSession session) {
        session.setAttribute("seenNotesCount", globalNotes(p).size());
        return "ok";
    }

    private List<Enrollment> activeRegs(Student s, Semester sem) {
        return sem == null ? List.of() : enrollments.findActive(s, EnrollmentStatus.REGISTERED, sem);
    }

    private Set<Long> registeredSectionIds(List<Enrollment> regs) {
        return regs.stream().map(e -> e.getSection().getId()).collect(Collectors.toSet());
    }

    private List<CourseSection> filterSections(Semester sem, String q, String faculty, String type) {
        if (sem == null)
            return List.of();
        Long fid = faculty == null || faculty.isBlank() ? null : Long.valueOf(faculty);
        return sections.findBySemesterOrderByCodeAsc(sem).stream()
                .filter(cs -> Fields.matches(q, cs.getCode(), cs.getSubject().getName(),
                        cs.getLecturer() == null ? "" : cs.getLecturer().getFullName()))
                .filter(cs -> fid == null || cs.getSubject().getFaculty().getId().equals(fid))
                .filter(cs -> type == null || type.isBlank() || cs.getSubject().getType().name().equals(type))
                .toList();
    }

    private void addCatalogFilters(Model m, String q, String faculty, String type) {
        m.addAttribute("q", q == null ? "" : q);
        m.addAttribute("faculty", faculty == null ? "" : faculty);
        m.addAttribute("type", type == null ? "" : type);
        m.addAttribute("faculties", faculties.findAllByOrderByNameAsc());
        m.addAttribute("types", SubjectType.values());
    }

    private Map<Long, Long> countsOf(List<CourseSection> list) {
        Map<Long, Long> out = new HashMap<>();
        for (CourseSection cs : list) {
            out.put(cs.getId(), enrollments.countBySectionAndStatus(cs, EnrollmentStatus.REGISTERED));
        }
        return out;
    }

    @GetMapping("")
    public String home(Principal p, Model m) {
        Student s = current.student(p);
        Semester sem = active();
        List<Enrollment> regs = activeRegs(s, sem);
        m.addAttribute("active", "home");
        m.addAttribute("pageTitle", "Tổng quan");
        m.addAttribute("student", s);
        m.addAttribute("semester", sem);
        m.addAttribute("regs", regs);
        m.addAttribute("credits", service.credits(regs));
        m.addAttribute("open", service.registrationOpen(sem));
        m.addAttribute("sectionCount", sem == null ? 0 : sections.findBySemesterOrderByCodeAsc(sem).size());
        m.addAttribute("recent", enrollments.findHistory(s).stream().limit(5).toList());
        return "student/home";
    }

    @GetMapping("/courses")
    public String courses(@RequestParam(required = false) String q,
            @RequestParam(required = false) String faculty,
            @RequestParam(required = false) String type,
            Principal p, Model m) {
        Student s = current.student(p);
        Semester sem = active();
        m.addAttribute("active", "courses");
        m.addAttribute("pageTitle", "Danh sách học phần");
        m.addAttribute("semester", sem);
        m.addAttribute("sections", filterSections(sem, q, faculty, type));
        m.addAttribute("regIds", registeredSectionIds(activeRegs(s, sem)));
        addCatalogFilters(m, q, faculty, type);
        return "student/courses";
    }

    @GetMapping("/courses/{id:\\d+}")
    public String courseDetail(@PathVariable Long id, Principal p, Model m) {
        Student s = current.student(p);
        Semester sem = active();
        CourseSection cs = sections.findById(id)
                .orElseThrow(() -> new BusinessException("Lớp học phần không tồn tại."));
        m.addAttribute("active", "courses");
        m.addAttribute("pageTitle", cs.getCode());
        m.addAttribute("section", cs);
        m.addAttribute("semester", sem);
        m.addAttribute("count", enrollments.countBySectionAndStatus(cs, EnrollmentStatus.REGISTERED));
        m.addAttribute("registered", registeredSectionIds(activeRegs(s, sem)).contains(id));
        m.addAttribute("open", service.registrationOpen(sem));
        return "student/section-detail";
    }

    @GetMapping("/register")
    public String registerPage(@RequestParam(required = false) String q,
            @RequestParam(required = false) String faculty,
            @RequestParam(required = false) String type,
            Principal p, Model m) {
        Student s = current.student(p);
        Semester sem = active();
        List<Enrollment> regs = activeRegs(s, sem);
        List<CourseSection> list = filterSections(sem, q, faculty, type);
        m.addAttribute("active", "register");
        m.addAttribute("pageTitle", "Đăng ký học phần");
        m.addAttribute("semester", sem);
        m.addAttribute("open", service.registrationOpen(sem));
        m.addAttribute("sections", list);
        m.addAttribute("counts", countsOf(list));
        m.addAttribute("regIds", registeredSectionIds(regs));
        m.addAttribute("regs", regs);
        m.addAttribute("credits", service.credits(regs));
        m.addAttribute("minCredits", sem == null ? 0 : sem.getMinCredits());
        m.addAttribute("maxCredits", sem == null ? 0 : sem.getMaxCredits());
        addCatalogFilters(m, q, faculty, type);
        return "student/register";
    }

    @GetMapping("/register/{id:\\d+}/confirm")
    public String confirm(@PathVariable Long id, Principal p, Model m) {
        Student s = current.student(p);
        Semester sem = active();
        CourseSection cs = sections.findById(id)
                .orElseThrow(() -> new BusinessException("Lớp học phần không tồn tại."));
        List<Enrollment> regs = activeRegs(s, sem);
        m.addAttribute("active", "register");
        m.addAttribute("pageTitle", "Xác nhận đăng ký");
        m.addAttribute("section", cs);
        m.addAttribute("semester", sem);
        m.addAttribute("open", service.registrationOpen(sem));
        m.addAttribute("credits", service.credits(regs));
        m.addAttribute("count", enrollments.countBySectionAndStatus(cs, EnrollmentStatus.REGISTERED));
        m.addAttribute("maxCredits", sem == null ? 0 : sem.getMaxCredits());
        return "student/confirm";
    }

    @PostMapping("/register/{id:\\d+}/confirm")
    public String confirmSubmit(@PathVariable Long id, Principal p) {
        Student s = current.student(p);
        Enrollment e = service.register(s, id);
        return "redirect:/sv/register/success?id=" + e.getId();
    }

    @GetMapping("/register/success")
    public String success(@RequestParam Long id, Principal p, Model m) {
        Student s = current.student(p);
        Enrollment e = enrollments.findById(id)
                .filter(x -> x.getStudent().getId().equals(s.getId()))
                .orElseThrow(() -> new BusinessException("Không tìm thấy đăng ký học phần."));
        m.addAttribute("active", "register");
        m.addAttribute("pageTitle", "Đăng ký thành công");
        m.addAttribute("enrollment", e);
        m.addAttribute("credits", service.credits(activeRegs(s, e.getSection().getSemester())));
        return "student/success";
    }

    @PostMapping("/enrollments/{id:\\d+}/cancel")
    public String cancel(@PathVariable Long id, Principal p, RedirectAttributes ra) {
        Student s = current.student(p);
        service.cancel(s, id);
        ra.addFlashAttribute("msg", "Đã hủy đăng ký học phần thành công.");
        return "redirect:/sv/register";
    }

    @GetMapping("/schedule")
    public String schedule(Principal p, Model m) {
        Student s = current.student(p);
        Semester sem = active();
        List<Enrollment> regs = activeRegs(s, sem);
        m.addAttribute("active", "schedule");
        m.addAttribute("pageTitle", "Thời khóa biểu");
        m.addAttribute("semester", sem);
        m.addAttribute("days", DayGroup.group(regs, Enrollment::getSection));
        m.addAttribute("credits", service.credits(regs));
        return "student/schedule";
    }

    @GetMapping("/history")
    public String history(Principal p, Model m) {
        Student s = current.student(p);
        Semester curSem = active();
        List<Enrollment> historyList = enrollments.findHistory(s).stream()
                .filter(e -> curSem == null || e.getSection().getSemester().getId().equals(curSem.getId()))
                .toList();
        int activeCredits = historyList.stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.REGISTERED)
                .mapToInt(e -> e.getSection().getSubject().getCredits())
                .sum();
        long tuitionTotal = activeCredits * 550000L;
        m.addAttribute("active", "history");
        m.addAttribute("pageTitle", "Lịch sử đăng ký");
        m.addAttribute("items", historyList);
        m.addAttribute("activeCredits", activeCredits);
        m.addAttribute("tuitionTotal", tuitionTotal);
        return "student/history";
    }

    @GetMapping("/grades")
    public String grades(Principal p, Model m) {
        Student s = current.student(p);
        Semester currentSem = active();
        List<Enrollment> items = enrollments.findHistory(s).stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.REGISTERED
                        && e.getTotal() != null
                        && (currentSem == null || !e.getSection().getSemester().getId().equals(currentSem.getId())))
                .toList();
        double weighted = 0;
        int credits = 0;
        for (Enrollment e : items) {
            if (e.getTotal() != null) {
                weighted += e.getTotal() * e.getSection().getSubject().getCredits();
                credits += e.getSection().getSubject().getCredits();
            }
        }
        m.addAttribute("active", "grades");
        m.addAttribute("pageTitle", "Kết quả học tập");
        m.addAttribute("items", items);
        m.addAttribute("gpa", credits == 0 ? null : Math.round(weighted / credits * 100) / 100.0);
        m.addAttribute("gradedCredits", credits);
        return "student/grades";
    }

    @GetMapping("/notifications")
    public String notifications(Model m, Principal p, jakarta.servlet.http.HttpSession session) {
        List<KV> notes = globalNotes(p);
        session.setAttribute("seenNotesCount", notes.size());
        m.addAttribute("hasNotes", false);
        m.addAttribute("active", "notifications");
        m.addAttribute("pageTitle", "Thông báo");
        m.addAttribute("notes", notes);
        return "student/notifications";
    }

    @GetMapping("/profile")
    public String profile(Principal p, Model m) {
        m.addAttribute("active", "profile");
        m.addAttribute("pageTitle", "Hồ sơ cá nhân");
        m.addAttribute("student", current.student(p));
        return "student/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@RequestParam(required = false) String email,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) MultipartFile avatar,
            Principal p, RedirectAttributes ra) {

        Student s = current.student(p);

        String url = avatars.store(avatar);

        if (url != null) {
            s.getUser().setAvatarUrl(url);
        }

        accounts.updateContact(s.getUser(), email, phone);
        s.setEmail(AccountService.blankToNull(email));
        s.setPhone(AccountService.blankToNull(phone));
        students.save(s);
        ra.addFlashAttribute("msg", "Đã cập nhật thông tin cá nhân.");
        return "redirect:/sv/profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@RequestParam(required = false) String currentPassword,
            @RequestParam(required = false) String newPassword,
            @RequestParam(required = false) String confirmPassword,
            Principal p, RedirectAttributes ra) {
        accounts.changePassword(current.user(p), currentPassword, newPassword, confirmPassword);
        ra.addFlashAttribute("msg", "Đã đổi mật khẩu thành công.");
        return "redirect:/sv/profile";
    }
}
