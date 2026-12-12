package vn.edu.uniportal.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class GlobalUploadExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleMaxSize(MaxUploadSizeExceededException ex, HttpServletRequest request, RedirectAttributes ra) {
        ra.addFlashAttribute("err", "Kích thước ảnh vượt quá giới hạn cho phép (tối đa 5MB).");
        ra.addFlashAttribute("error", "Kích thước ảnh vượt quá giới hạn cho phép (tối đa 5MB).");
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            return "redirect:" + referer;
        }
        String uri = request.getRequestURI();
        if (uri.startsWith("/admin")) return "redirect:/admin/users";
        if (uri.startsWith("/gv")) return "redirect:/gv/profile";
        return "redirect:/sv/profile";
    }
}
