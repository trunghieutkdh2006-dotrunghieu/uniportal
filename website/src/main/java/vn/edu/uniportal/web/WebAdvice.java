package vn.edu.uniportal.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.uniportal.domain.User;
import vn.edu.uniportal.service.BusinessException;
import vn.edu.uniportal.service.CurrentUserService;

import java.security.Principal;

/** Thêm người dùng hiện tại vào mọi trang và chuyển lỗi nghiệp vụ thành thông báo (flash). */
@ControllerAdvice
public class WebAdvice {

    private final CurrentUserService current;

    public WebAdvice(CurrentUserService current) {
        this.current = current;
    }

    @ModelAttribute("me")
    public User me(Principal principal) {
        if (principal == null) return null;
        try {
            return current.user(principal);
        } catch (BusinessException ex) {
            return null;
        }
    }

    @ExceptionHandler(BusinessException.class)
    public String onBusiness(BusinessException ex, HttpServletRequest req, RedirectAttributes ra) {
        ra.addFlashAttribute("error", ex.getMessage());
        String ref = req.getHeader("Referer");
        return "redirect:" + (ref != null && ref.startsWith(req.getScheme()) ? ref : "/");
    }
}
