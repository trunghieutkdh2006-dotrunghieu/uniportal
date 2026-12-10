package vn.edu.uniportal.web.admin;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import vn.edu.uniportal.domain.Enrollment;
import vn.edu.uniportal.domain.EnrollmentStatus;
import vn.edu.uniportal.repo.EnrollmentRepository;
import vn.edu.uniportal.web.AdminController;
import vn.edu.uniportal.web.AdminCrudController;
import vn.edu.uniportal.web.ui.KV;

import java.time.format.DateTimeFormatter;
import java.util.*;

@ControllerAdvice(assignableTypes = {AdminController.class, AdminCrudController.class})
@Controller
@RequestMapping("/admin")
public class AdminNotificationAdvice {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final EnrollmentRepository enrollments;

    public AdminNotificationAdvice(EnrollmentRepository enrollments) {
        this.enrollments = enrollments;
    }

    @ModelAttribute("notes")
    public List<KV> adminNotes() {
        List<Enrollment> all = enrollments.findAllWithDetails();
        all.sort((a, b) -> {
            if (a.getRegisteredAt() == null) return 1;
            if (b.getRegisteredAt() == null) return -1;
            return b.getRegisteredAt().compareTo(a.getRegisteredAt());
        });
        List<KV> list = new ArrayList<>();
        for (Enrollment e : all.stream().limit(20).toList()) {
            String sv = e.getStudent().getFullName() + " (" + e.getStudent().getCode() + ")";
            String sec = e.getSection().getCode();
            String time = e.getRegisteredAt() != null ? e.getRegisteredAt().format(DT) : "Mới cập nhật";
            if (e.getStatus() == EnrollmentStatus.CANCELLED) {
                list.add(new KV(time, sv + " đã hủy lớp " + sec + "."));
            } else {
                list.add(new KV(time, sv + " đã đăng ký lớp " + sec + "."));
            }
        }
        return list;
    }

    @ModelAttribute("hasNotes")
    public boolean hasNotes(HttpSession session) {
        int currentCount = enrollments.findAllWithDetails().size();
        Integer seenCount = (Integer) session.getAttribute("adminSeenNotesCount");
        return currentCount > (seenCount != null ? seenCount : 0);
    }

    @GetMapping("/notifications/mark-read")
    @ResponseBody
    public String markRead(HttpSession session) {
        session.setAttribute("adminSeenNotesCount", enrollments.findAllWithDetails().size());
        return "ok";
    }
}
