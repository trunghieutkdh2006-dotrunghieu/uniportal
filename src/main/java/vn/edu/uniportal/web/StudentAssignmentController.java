package vn.edu.uniportal.web;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.uniportal.domain.*;
import vn.edu.uniportal.repo.*;
import vn.edu.uniportal.service.*;

import java.io.PrintWriter;
import java.io.StringWriter;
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

    public record AssignmentItem(Assignment assignment, List<Submission> submissions, Double officialScore) {}
    public record GradeSummary(Enrollment enrollment, CourseGradingPolicy policy, AssignmentGradingService.GradeEvaluation eval) {}

    @GetMapping
    public String list(Principal p, Model model) {
        try {
            if (p == null) return "redirect:/login";
            Student s = current.student(p);
            if (s == null) return "redirect:/login";

            List<Enrollment> myEnrs = enrollments.findByStudent(s).stream()
                    .filter(e -> e.getStatus() == EnrollmentStatus.REGISTERED)
                    .toList();
            List<CourseSection> mySections = myEnrs.stream().map(Enrollment::getSection).toList();

            List<Assignment> list = mySections.isEmpty() ? List.of() : assignments.findBySectionInOrderByDueDateAsc(mySections);
            List<AssignmentItem> items = new ArrayList<>();
            for (Assignment a : list) {
                items.add(new AssignmentItem(
                        a,
                        submissions.findByAssignmentAndStudentOrderByAttemptNumberAsc(a, s),
                        gradingService.resolveAssignmentScore(a, s)
                ));
            }

            List<GradeSummary> gradeSummaries = new ArrayList<>();
            for (Enrollment e : myEnrs) {
                gradeSummaries.add(new GradeSummary(
                        e,
                        gradingService.getOrCreatePolicy(e.getSection()),
                        gradingService.evaluateEnrollment(e)
                ));
            }

            model.addAttribute("student", s);
            model.addAttribute("items", items);
            model.addAttribute("gradeSummaries", gradeSummaries);
            model.addAttribute("active", "assignments");
            return "student/assignments";
        } catch (Exception ex) {
            StringWriter sw = new StringWriter();
            ex.printStackTrace(new PrintWriter(sw));
            model.addAttribute("err", "LỖI CHI TIẾT: " + ex.toString() + " | " + sw.toString());
            model.addAttribute("student", new Student());
            model.addAttribute("items", List.of());
            model.addAttribute("gradeSummaries", List.of());
            return "student/assignments";
        }
    }

    @PostMapping("/{id}/submit")
    public String submit(@PathVariable Long id,
                         @RequestParam String content,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime simulatedTime,
                         Principal p, RedirectAttributes ra) {
        try {
            Student s = current.student(p);
            LocalDateTime submitAt = simulatedTime != null ? simulatedTime : LocalDateTime.now();
            Submission sub = gradingService.submitAssignment(id, s, content, submitAt);
            ra.addFlashAttribute("msg", "Đã nộp bài thành công (Lần " + sub.getAttemptNumber() + ", trừ nộp muộn: " + sub.getPenaltyApplied() + "%).");
        } catch (Exception ex) {
            ra.addFlashAttribute("err", ex.getMessage());
        }
        return "redirect:/sv/assignments";
    }
}
