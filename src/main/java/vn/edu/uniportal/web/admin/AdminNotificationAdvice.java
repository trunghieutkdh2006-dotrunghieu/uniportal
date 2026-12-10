package vn.edu.uniportal.web.admin;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import vn.edu.uniportal.domain.*;
import vn.edu.uniportal.repo.*;
import vn.edu.uniportal.web.AdminController;
import vn.edu.uniportal.web.AdminCrudController;
import vn.edu.uniportal.web.ui.KV;

import java.time.format.DateTimeFormatter;
import java.util.*;

@ControllerAdvice(assignableTypes = {
    AdminController.class,
    AdminCrudController.class
})
@Controller
@RequestMapping("/admin")
public class AdminNotificationAdvice {

    private static final DateTimeFormatter DT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final EnrollmentRepository enrollments;
    private final CourseSectionRepository sections;
    private final SemesterRepository semesters;

    public AdminNotificationAdvice(
            EnrollmentRepository enrollments,
            CourseSectionRepository sections,
            SemesterRepository semesters) {

        this.enrollments = enrollments;
        this.sections = sections;
        this.semesters = semesters;
    }

    @ModelAttribute("notes")
    public List<KV> adminNotes() {

        List<KV> list = new ArrayList<>();

        Semester active =
                semesters.findFirstByActiveTrue().orElse(null);

        if (active != null) {

            for (CourseSection sec :
                    sections.findBySemesterOrderByCodeAsc(active)) {

                long count = enrollments.countBySectionAndStatus(
                        sec,
                        EnrollmentStatus.REGISTERED
                );

                if (sec.getCapacity() > 0 &&
                    count >= Math.ceil(sec.getCapacity() * 0.9)) {

                    list.add(new KV(
                            "Cảnh báo sĩ số",
                            "Lớp " + sec.getCode()
                            + " sắp đầy (" + count
                            + "/" + sec.getCapacity() + " SV)."
                    ));
                }
            }
        }

        List<Enrollment> all =
                new ArrayList<>(enrollments.findAllWithDetails());

        all.sort((a, b) -> {

            if (a.getRegisteredAt() == null &&
                b.getRegisteredAt() == null) return 0;

            if (a.getRegisteredAt() == null) return 1;

            if (b.getRegisteredAt() == null) return -1;

            return b.getRegisteredAt()
                    .compareTo(a.getRegisteredAt());
        });

        for (Enrollment e : all.stream().limit(20).toList()) {

            String sv = e.getStudent().getFullName()
                    + " (" + e.getStudent().getCode() + ")";

            String sec = e.getSection().getCode();

            String time = e.getRegisteredAt() != null
                    ? e.getRegisteredAt().format(DT)
                    : "Mới cập nhật";

            if (e.getStatus() == EnrollmentStatus.CANCELLED) {

                list.add(new KV(
                        time,
                        sv + " đã hủy lớp " + sec + "."
                ));

            } else {

                list.add(new KV(
                        time,
                        sv + " đã đăng ký lớp " + sec + "."
                ));
            }
        }

        return list;
    }

    @ModelAttribute("hasNotes")
    public boolean hasNotes(HttpSession session) {

        int currentCount = adminNotes().size();

        Integer seenCount =
                (Integer) session.getAttribute("adminSeenNotesCount");

        return currentCount >
                (seenCount != null ? seenCount : 0);
    }

    @GetMapping("/notifications/mark-read")
    @ResponseBody
    public String markRead(HttpSession session) {

        session.setAttribute(
                "adminSeenNotesCount",
                adminNotes().size()
        );

        return "ok";
    }
}
