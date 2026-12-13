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

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.*;

@Controller
@RequestMapping("/gv/assignments")
@RequiredArgsConstructor
public class LecturerAssignmentController {

    private final CurrentUserService current;
    private final CourseSectionRepository sections;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final AssignmentGradingService gradingService;

    @GetMapping
    public String list(Principal p, Model model) {
        Lecturer gv = current.lecturer(p);
        List<CourseSection> mySections = sections.findAll().stream()
                .filter(s -> s.getLecturer() != null && s.getLecturer().getId().equals(gv.getId()))
                .toList();

        List<Assignment> list = mySections.isEmpty() ? List.of() : assignments.findBySectionInOrderByDueDateAsc(mySections);
        List<Map<String, Object>> items = new ArrayList<>();
        for (Assignment a : list) {
            Map<String, Object> row = new HashMap<>();
            row.put("assignment", a);
            row.put("submissions", submissions.findByAssignmentOrderByStudentIdAscAttemptNumberAsc(a));
            items.add(row);
        }

        model.addAttribute("lecturer", gv);
        model.addAttribute("mySections", mySections);
        model.addAttribute("items", items);
        return "lecturer/assignments";
    }

    @PostMapping("/create")
    public String create(@RequestParam Long sectionId,
                         @RequestParam String title,
                         @RequestParam(required = false) String description,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDate,
                         @RequestParam(defaultValue = "15") int gracePeriodMinutes,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime cutoffDate,
                         @RequestParam(defaultValue = "10") double penaltyPercentPerUnit,
                         @RequestParam(defaultValue = "DAY") String penaltyUnit,
                         @RequestParam(defaultValue = "3") int maxAttempts,
                         @RequestParam(defaultValue = "HIGHEST") String attemptSelectionRule,
                         RedirectAttributes ra) {
        CourseSection sec = sections.findById(sectionId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy lớp học phần."));
        Assignment a = new Assignment();
        a.setSection(sec);
        a.setTitle(title);
        a.setDescription(description);
        a.setDueDate(dueDate);
        a.setGracePeriodMinutes(gracePeriodMinutes);
        a.setCutoffDate(cutoffDate);
        a.setPenaltyPercentPerUnit(penaltyPercentPerUnit);
        a.setPenaltyUnit(penaltyUnit);
        a.setMaxAttempts(maxAttempts);
        a.setAttemptSelectionRule(attemptSelectionRule);
        assignments.save(a);
        ra.addFlashAttribute("msg", "Đã giao bài tập \"" + title + "\" thành công.");
        return "redirect:/gv/assignments";
    }

    @PostMapping("/submissions/{id}/grade")
    public String grade(@PathVariable Long id,
                        @RequestParam double rawScore,
                        @RequestParam(required = false) String feedback,
                        RedirectAttributes ra) {
        try {
            Submission sub = gradingService.gradeSubmission(id, rawScore, feedback);
            ra.addFlashAttribute("msg", "Đã chấm điểm (Gốc: " + rawScore + " → Thực nhận sau trừ muộn: " + sub.getFinalScore() + ").");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("err", ex.getMessage());
        }
        return "redirect:/gv/assignments";
    }
}
