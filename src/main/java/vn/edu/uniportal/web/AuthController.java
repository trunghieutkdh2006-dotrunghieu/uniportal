package vn.edu.uniportal.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.edu.uniportal.domain.Role;
import vn.edu.uniportal.domain.Semester;
import vn.edu.uniportal.domain.Student;
import vn.edu.uniportal.domain.User;
import vn.edu.uniportal.repo.FacultyRepository;
import vn.edu.uniportal.repo.SemesterRepository;
import vn.edu.uniportal.repo.StudentRepository;
import vn.edu.uniportal.repo.UserRepository;
import vn.edu.uniportal.service.AccountService;
import vn.edu.uniportal.service.BusinessException;

import java.util.Map;

@Controller
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserRepository users;
    private final StudentRepository students;
    private final FacultyRepository faculties;
    private final AccountService accounts;

    public AuthController(UserRepository users, StudentRepository students,
            FacultyRepository faculties, AccountService accounts) {
        this.users = users;
        this.students = students;
        this.faculties = faculties;
        this.accounts = accounts;
    }

    @Autowired
    private SemesterRepository semesters;

    @GetMapping("/login")
    public String login(Model model) {
        Semester active = semesters.findFirstByActiveTrue().orElse(null);
        model.addAttribute("activeSemester", active);
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Model m) {
        m.addAttribute("faculties", faculties.findAllByOrderByNameAsc());
        return "auth/register";
    }

    /**
     * Sinh viên kích hoạt tài khoản: mã sinh viên phải đã có trong hồ sơ do Phòng
     * Đào tạo nhập,
     * họ tên phải khớp hồ sơ, và tài khoản chưa được kích hoạt trước đó.
     */
    @PostMapping("/register")
    public String register(@RequestParam Map<String, String> p, Model m) {
        try {
            String code = AccountService.blankToNull(p.get("studentCode"));
            String fullName = AccountService.blankToNull(p.get("fullName"));
            String email = AccountService.blankToNull(p.get("email"));
            String password = p.get("password");
            if (code == null)
                throw new BusinessException("Vui lòng nhập mã sinh viên.");
            if (fullName == null)
                throw new BusinessException("Vui lòng nhập họ và tên.");
            if (!"on".equals(p.get("terms")))
                throw new BusinessException("Bạn cần đồng ý với quy chế đào tạo.");

            Student s = students.findByCode(code)
                    .orElseThrow(() -> new BusinessException(
                            "Mã sinh viên không có trong hồ sơ. Vui lòng liên hệ Phòng Đào tạo."));
            if (s.getUser() != null)
                throw new BusinessException("Tài khoản của sinh viên này đã được kích hoạt.");
            if (!s.getFullName().trim().equalsIgnoreCase(fullName)) {
                throw new BusinessException("Họ và tên không khớp với hồ sơ sinh viên.");
            }
            if (s.getEmail() != null && email != null && !s.getEmail().equalsIgnoreCase(email)) {
                throw new BusinessException("Email không khớp với hồ sơ sinh viên.");
            }
            String mail = s.getEmail() != null ? s.getEmail() : email;
            if (mail != null && users.existsByEmail(mail))
                throw new BusinessException("Email đã được sử dụng.");
            if (users.existsByUsername(code))
                throw new BusinessException("Tài khoản đã tồn tại.");
            accounts.validateNewPassword(password, p.get("confirmPassword"));

            User u = new User();
            u.setUsername(code);
            u.setFullName(s.getFullName());
            u.setEmail(mail);
            u.setPhone(AccountService.blankToNull(p.get("phone")));
            u.setRole(Role.STUDENT);
            u.setPassword(accounts.encode(password));
            s.setUser(users.save(u));
            students.save(s);
            return "redirect:/login?registered";
        } catch (BusinessException ex) {
            m.addAttribute("error", ex.getMessage());
            m.addAttribute("faculties", faculties.findAllByOrderByNameAsc());
            return "auth/register";
        }
    }

    @GetMapping("/forgot-password")
    public String forgotForm() {
        return "auth/forgot";
    }

    /**
     * Yêu cầu khôi phục mật khẩu. Hệ thống chưa cấu hình gửi email, nên yêu cầu
     * được ghi nhận trong nhật ký
     * để Phòng Đào tạo đặt lại mật khẩu trong mục Quản lý tài khoản. Phản hồi không
     * tiết lộ tài khoản có tồn tại hay không.
     */
    @PostMapping("/forgot-password")
    public String forgot(@RequestParam(required = false) String account, Model m) {
        if (account != null && !account.isBlank()) {
            log.info("Yêu cầu khôi phục mật khẩu cho: {}", account.trim());
        }
        m.addAttribute("sent", true);
        return "auth/forgot";
    }
}
