package vn.edu.uniportal.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.edu.uniportal.domain.User;
import vn.edu.uniportal.service.CurrentUserService;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;

@Controller
public class HomeController {

    private final CurrentUserService current;

    public HomeController(CurrentUserService current) {
        this.current = current;
    }

    /** Điều hướng theo vai trò sau khi đăng nhập. */
    @GetMapping("/")
    public String root(Principal principal) {
        if (principal == null) return "redirect:/login";
        User u = current.user(principal);
        return switch (u.getRole()) {
            case ADMIN -> "redirect:/admin";
            case LECTURER -> "redirect:/gv";
            case STUDENT -> "redirect:/sv";
        };
    }

    /** Tìm kiếm toàn cục ở thanh trên cùng: chuyển sang danh sách phù hợp của từng vai trò. */
    @GetMapping("/search")
    public String search(@RequestParam(required = false) String q, Principal principal) {
        String enc = URLEncoder.encode(q == null ? "" : q, StandardCharsets.UTF_8);
        User u = current.user(principal);
        return switch (u.getRole()) {
            case ADMIN -> "redirect:/admin/students?q=" + enc;
            case LECTURER -> "redirect:/gv/students?q=" + enc;
            case STUDENT -> "redirect:/sv/courses?q=" + enc;
        };
    }
}
