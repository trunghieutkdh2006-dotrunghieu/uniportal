package vn.edu.uniportal.web;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.uniportal.domain.*;
import vn.edu.uniportal.repo.*;
import vn.edu.uniportal.service.*;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.*;

@Controller
@RequestMapping("/sv/assignments")
@RequiredArgsConstructor
public class StudentAssignmentController {

    private final CurrentUserService current;
    private final EnrollmentRepository enrollments;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final AssignmentGradingService gradingService;

    @GetMapping
    public String list(Principal p, Model model) {
        Student s = current.student(p);
        List<CourseSection> mySections = enrollments.findByStudent(s).stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.REGISTERED)
                .map(Enrollment::getSection).toList();

        List<Assignment> list = mySections.isEmpty() ? List.of() : assignments.findBySectionInOrderByDueDateAsc(mySections);
        List<Map<String, Object>> items = new ArrayList<>();
        for (Assignment a : list) {
            Map<String, Object> row = new HashMap<>();
            row.put("assignment", a);
            row.put("submissions", submissions.findByAssignmentAndStudentOrderByAttemptNumberAsc(a, s));
            row.put("officialScore", gradingService.resolveAssignmentScore(a, s));
            items.add(row);
        }

        model.addAttribute("student", s);
        model.addAttribute("items", items);
        model.addAttribute("active", "assignments");
        return "student/assignments";
    }

    @PostMapping("/{id}/submit")
    public String submit(@PathVariable Long id, @RequestParam String content, Principal p, RedirectAttributes ra) {
        try {
            Student s = current.student(p);
            Submission sub = gradingService.submitAssignment(id, s, content, LocalDateTime.now());
            ra.addFlashAttribute("msg", "Đã nộp bài thành công (Lần " + sub.getAttemptNumber() + ", mức trừ nộp muộn: " + sub.getPenaltyApplied() + "%).");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("err", ex.getMessage());
        }
        return "redirect:/sv/assignments";
    }
}
