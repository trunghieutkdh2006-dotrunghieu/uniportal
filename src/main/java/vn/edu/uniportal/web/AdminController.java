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
import vn.edu.uniportal.web.ui.Field;
import vn.edu.uniportal.web.ui.Fields;

import java.security.Principal;
import java.util.*;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final CurrentUserService current;
    private final AccountService accounts;
    private final AvatarStorageService avatars = new AvatarStorageService();
    private final StudentRepository students;
    private final LecturerRepository lecturers;
    private final SubjectRepository subjects;
    private final SemesterRepository semesters;
    private final CourseSectionRepository sections;
    private final EnrollmentRepository enrollments;

    public AdminController(CurrentUserService current, AccountService accounts, StudentRepository students,
                           LecturerRepository lecturers, SubjectRepository subjects, SemesterRepository semesters,
                           CourseSectionRepository sections, EnrollmentRepository enrollments) {
        this.current = current;
        this.accounts = accounts;
        this.students = students;
        this.lecturers = lecturers;
        this.subjects = subjects;
        this.semesters = semesters;
        this.sections = sections;
        this.enrollments = enrollments;
    }

    @GetMapping({"", "/"})
    public String dashboard(Model m) {
        Semester sem = semesters.findFirstByActiveTrue().orElse(null);
        Map<CourseSection, Long> stats = new LinkedHashMap<>();
        if (sem != null) {
            for (CourseSection cs : sections.findBySemesterOrderByCodeAsc(sem)) {
                stats.put(cs, enrollments.countBySectionAndStatus(cs, EnrollmentStatus.REGISTERED));
            }
        }
        m.addAttribute("active", "dashboard");
        m.addAttribute("pageTitle", "Dashboard");
        m.addAttribute("studentCount", students.count());
        m.addAttribute("lecturerCount", lecturers.count());
        m.addAttribute("subjectCount", subjects.count());
        m.addAttribute("semester", sem);
        m.addAttribute("sectionCount", stats.size());
        m.addAttribute("registrationCount", sem == null ? 0 : enrollments.countBySemester(sem, EnrollmentStatus.REGISTERED));
        m.addAttribute("sectionStats", stats);
        return "admin/dashboard";
    }

    /** Cấu hình đợt đăng ký học phần = chỉnh sửa học kỳ đang hoạt động. */
    @GetMapping("/config/registration")
    public String registrationConfig() {
        return semesters.findFirstByActiveTrue()
                .map(s -> "redirect:/admin/semesters/" + s.getId() + "/edit")
                .orElse("redirect:/admin/semesters");
    }

    @GetMapping("/settings")
    public String settingsForm(Principal p, Model m) {
        m.addAttribute("avatarSettings", true);

        User u = current.user(p);
        return renderSettings(m, u, null, null);
    }

    @PostMapping("/settings")
    public String saveSettings(
            @RequestParam Map<String, String> params,
            @RequestParam(required = false) MultipartFile avatar,
            Principal p, Model m, RedirectAttributes ra) {
        User u = current.user(p);
        try {
            String fullName = Fields.trimOrNull(params.get("fullName"));
            if (fullName == null) throw new BusinessException("Vui lòng nhập họ và tên.");
            u.setFullName(fullName);

            String url = avatars.store(avatar);

            if (url != null) {
                u.setAvatarUrl(url);
            }
            accounts.updateContact(u, params.get("email"), params.get("phone"));
            String next = params.get("newPassword");
            if (next != null && !next.isBlank()) {
                accounts.changePassword(u, params.get("currentPassword"), next, params.get("confirmPassword"));
            }
            ra.addFlashAttribute("msg", "Đã lưu cài đặt hệ thống.");
            return "redirect:/admin/settings";
        } catch (BusinessException ex) {
            return renderSettings(m, u, params, ex.getMessage());
        }
    }

    private String renderSettings(Model m, User u, Map<String, String> v, String error) {
        List<Field> fields = List.of(
                Fields.text("fullName", "Họ và tên", Fields.val(v, "fullName", u.getFullName()), true),
                Fields.email("email", "Email", Fields.val(v, "email", u.getEmail())),
                Fields.text("phone", "Số điện thoại", Fields.val(v, "phone", u.getPhone()), false),
                Fields.password("currentPassword", "Mật khẩu hiện tại (chỉ nhập khi đổi mật khẩu)", false),
                Fields.password("newPassword", "Mật khẩu mới", false),
                Fields.password("confirmPassword", "Xác nhận mật khẩu mới", false));
        m.addAttribute("active", "settings");
        m.addAttribute("pageTitle", "Cài đặt hệ thống");
        m.addAttribute("title", "Cài đặt hệ thống");
        m.addAttribute("fields", fields);
        m.addAttribute("action", "/admin/settings");
        m.addAttribute("cancelUrl", "/admin");
        m.addAttribute("error", error);
        return "admin/form";
    }
}
