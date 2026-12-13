package vn.edu.uniportal.web;

import lombok.*;
import org.springframework.core.io.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.uniportal.domain.*;
import vn.edu.uniportal.repo.*;
import vn.edu.uniportal.service.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.*;
import java.util.stream.Stream;

@Controller
@RequestMapping("/sv/assignments")
@RequiredArgsConstructor
public class StudentAssignmentController {

    private final CurrentUserService current;
    private final SemesterRepository semesters;
    private final EnrollmentRepository enrollments;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final AssignmentGradingService gradingService;

    @Getter @AllArgsConstructor
    public static class AssignmentItem {
        private final Assignment assignment;
        private final List<Submission> submissions;
        private final Double officialScore;
        private final String statusCode;
        private final String statusLabel;
        private final String cleanDescription;
        private final String attachmentName;
    }

    @Getter @AllArgsConstructor
    public static class GradeSummary {
        private final Enrollment enrollment;
        private final CourseGradingPolicy policy;
        private final AssignmentGradingService.GradeEvaluation eval;
    }

    private static final Pattern ATT_PATTERN = Pattern.compile("\\[Đề bài đính kèm:\\s*(.+?)\\]");
    @GetMapping
    public String list(@RequestParam(required = false) Long selectedId,
                       @RequestParam(required = false) Long sectionId,
                       @RequestParam(defaultValue = "ALL") String tab,
                       @RequestParam(required = false) String q,
                       Principal p, Model model) {
        if (p == null) return "redirect:/login";
        Student s = current.student(p);
        if (s == null) return "redirect:/login";

        List<Enrollment> myEnrs = enrollments.findByStudent(s).stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.REGISTERED).toList();
        List<CourseSection> mySections = myEnrs.stream().map(Enrollment::getSection).toList();
        List<Assignment> list = mySections.isEmpty() ? List.of() : assignments.findBySectionInOrderByDueDateAsc(mySections);

        LocalDateTime now = LocalDateTime.now();
        List<AssignmentItem> allItems = new ArrayList<>();
        int pendingCount = 0, submittedCount = 0, gradedCount = 0, overdueCount = 0;
        double scoreSum = 0;

        for (Assignment a : list) {
            if (sectionId != null && !a.getSection().getId().equals(sectionId)) continue;
            List<Submission> subs = submissions.findByAssignmentAndStudentOrderByAttemptNumberAsc(a, s);
            Double official = gradingService.resolveAssignmentScore(a, s);
            String stCode, stLabel;
            if (official != null) {
                stCode = "GRADED"; stLabel = "Đã chấm"; gradedCount++; submittedCount++; scoreSum += official;
            } else if (!subs.isEmpty()) {
                stCode = "SUBMITTED"; stLabel = "Đã nộp"; submittedCount++;
            } else if (now.isAfter(a.getDueDate())) {
                stCode = "OVERDUE"; stLabel = "Quá hạn"; overdueCount++; pendingCount++;
            } else {
                stCode = "PENDING"; stLabel = "Chưa nộp"; pendingCount++;
            }
            String rawDesc = a.getDescription() != null ? a.getDescription() : "";
            String attName = null;
            Matcher m = ATT_PATTERN.matcher(rawDesc);
            if (m.find()) { attName = m.group(1).trim(); rawDesc = m.replaceAll("").trim(); }
            allItems.add(new AssignmentItem(a, subs, official, stCode, stLabel, rawDesc, attName));
        }

        List<AssignmentItem> filtered = allItems.stream().filter(it -> {
            if ("PENDING".equals(tab) && !("PENDING".equals(it.getStatusCode()) || "OVERDUE".equals(it.getStatusCode()))) return false;
            if ("SUBMITTED".equals(tab) && !("SUBMITTED".equals(it.getStatusCode()) || "GRADED".equals(it.getStatusCode()))) return false;
            if ("GRADED".equals(tab) && !"GRADED".equals(it.getStatusCode())) return false;
            if ("OVERDUE".equals(tab) && !"OVERDUE".equals(it.getStatusCode())) return false;
            if (q != null && !q.isBlank()) {
                String kw = q.toLowerCase();
                return it.getAssignment().getTitle().toLowerCase().contains(kw) || it.getAssignment().getSection().getCode().toLowerCase().contains(kw);
            }
            return true;
        }).toList();

        AssignmentItem selected = filtered.isEmpty() ? null : filtered.get(0);
        if (selectedId != null) {
            for (AssignmentItem it : allItems) {
                if (it.getAssignment().getId().equals(selectedId)) { selected = it; break; }
            }
        }

        List<GradeSummary> gradeSummaries = new ArrayList<>();
        for (Enrollment e : myEnrs) {
            gradeSummaries.add(new GradeSummary(e, gradingService.getOrCreatePolicy(e.getSection()), gradingService.evaluateEnrollment(e)));
        }

        model.addAttribute("student", s);
        model.addAttribute("activeSem", semesters.findFirstByActiveTrue().orElse(null));
        model.addAttribute("mySections", mySections);
        model.addAttribute("sectionId", sectionId);
        model.addAttribute("allItems", allItems);
        model.addAttribute("items", filtered);
        model.addAttribute("selected", selected);
        model.addAttribute("tab", tab);
        model.addAttribute("q", q);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("submittedCount", submittedCount);
        model.addAttribute("gradedCount", gradedCount);
        model.addAttribute("overdueCount", overdueCount);
        model.addAttribute("avgScore", gradedCount > 0 ? Math.round((scoreSum / gradedCount) * 10.0) / 10.0 : null);
        model.addAttribute("gradeSummaries", gradeSummaries);
        model.addAttribute("active", "assignments");
        return "student/assignments";
    }

    @GetMapping("/{id}/attachment")
    public ResponseEntity<Resource> downloadAttachment(@PathVariable Long id) {
        try {
            Assignment a = assignments.findById(id).orElse(null);
            if (a == null || a.getDescription() == null) return ResponseEntity.notFound().build();
            Matcher m = ATT_PATTERN.matcher(a.getDescription());
            if (!m.find()) return ResponseEntity.notFound().build();
            String origName = m.group(1).trim();
            Path dir = Paths.get("uploads/assignments");
            if (!Files.exists(dir)) return ResponseEntity.notFound().build();
            try (Stream<Path> files = Files.list(dir)) {
                Optional<Path> match = files.filter(f -> f.getFileName().toString().endsWith("_" + origName))
                        .max(Comparator.comparingLong(f -> f.toFile().lastModified()));
                if (match.isEmpty()) return ResponseEntity.notFound().build();
                Resource res = new UrlResource(match.get().toUri());
                String encoded = URLEncoder.encode(origName, StandardCharsets.UTF_8).replace("+", "%20");
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).body(res);
            }
        } catch (Exception e) { return ResponseEntity.internalServerError().build(); }
    }
    @PostMapping("/{id}/submit")
    public String submit(@PathVariable Long id, @RequestParam(required = false) String content,
                         @RequestParam(required = false) MultipartFile file,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime simulatedTime,
                         Principal p, RedirectAttributes ra) {
        try {
            Student s = current.student(p);
            String finalContent = (content != null && !content.isBlank()) ? content.trim() : "";
            if (file != null && !file.isEmpty()) {
                Path dir = Paths.get("uploads/submissions");
                Files.createDirectories(dir);
                String fname = s.getCode() + "_" + System.currentTimeMillis() + "_" + file.getOriginalFilename();
                Files.copy(file.getInputStream(), dir.resolve(fname), StandardCopyOption.REPLACE_EXISTING);
                finalContent = "[Tệp: " + file.getOriginalFilename() + "] " + finalContent;
            }
            if (finalContent.isBlank()) throw new BusinessException("Vui lòng chọn tệp đính kèm hoặc nhập ghi chú bài làm.");
            Submission sub = gradingService.submitAssignment(id, s, finalContent, simulatedTime != null ? simulatedTime : LocalDateTime.now());
            ra.addFlashAttribute("msg", "Đã xác nhận nộp bài (Lần " + sub.getAttemptNumber() + ", trừ nộp muộn: " + sub.getPenaltyApplied() + "%).");
        } catch (Exception ex) { ra.addFlashAttribute("err", ex.getMessage()); }
        return "redirect:/sv/assignments?selectedId=" + id;
    }

    @PostMapping("/{id}/edit-submission")
    public String editSubmission(@PathVariable Long id, @RequestParam(required = false) String content,
                                 @RequestParam(required = false) MultipartFile file,
                                 Principal p, RedirectAttributes ra) {
        try {
            Student s = current.student(p);
            Assignment a = assignments.findById(id).orElseThrow(() -> new BusinessException("Không tìm thấy bài tập."));
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime hardLimit = a.getCutoffDate() != null ? a.getCutoffDate() : a.getDueDate();
            if (hardLimit != null && now.isAfter(hardLimit)) throw new BusinessException("Đã quá hạn nộp bài, không thể chỉnh sửa.");
            List<Submission> subs = submissions.findByAssignmentAndStudentOrderByAttemptNumberAsc(a, s);
            if (subs.isEmpty()) throw new BusinessException("Bạn chưa có bài nộp nào để chỉnh sửa.");
            Submission latest = subs.get(subs.size() - 1);
            if (latest.getFinalScore() != null) throw new BusinessException("Bài nộp đã được giảng viên chấm điểm, không thể chỉnh sửa.");
            String finalContent = (content != null && !content.isBlank()) ? content.trim() : "";
            if (file != null && !file.isEmpty()) {
                Path dir = Paths.get("uploads/submissions");
                Files.createDirectories(dir);
                String fname = s.getCode() + "_" + System.currentTimeMillis() + "_" + file.getOriginalFilename();
                Files.copy(file.getInputStream(), dir.resolve(fname), StandardCopyOption.REPLACE_EXISTING);
                finalContent = "[Tệp: " + file.getOriginalFilename() + "] " + finalContent;
            }
            if (finalContent.isBlank()) throw new BusinessException("Vui lòng chọn tệp mới hoặc nhập ghi chú cập nhật.");
            latest.setContent(finalContent);
            latest.setSubmittedAt(now);
            submissions.save(latest);
            ra.addFlashAttribute("msg", "Đã cập nhật lại bài nộp (Lần " + latest.getAttemptNumber() + ") thành công.");
        } catch (Exception ex) { ra.addFlashAttribute("err", ex.getMessage()); }
        return "redirect:/sv/assignments?selectedId=" + id;
    }

    @PostMapping("/{id}/delete-submission")
    public String deleteSubmission(@PathVariable Long id, @RequestParam(required = false) Long subId,
                                   Principal p, RedirectAttributes ra) {
        try {
            Student s = current.student(p);
            Assignment a = assignments.findById(id).orElseThrow(() -> new BusinessException("Không tìm thấy bài tập."));
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime hardLimit = a.getCutoffDate() != null ? a.getCutoffDate() : a.getDueDate();
            if (hardLimit != null && now.isAfter(hardLimit)) throw new BusinessException("Đã quá hạn nộp bài, không thể xóa bài nộp.");
            List<Submission> subs = submissions.findByAssignmentAndStudentOrderByAttemptNumberAsc(a, s);
            if (subs.isEmpty()) throw new BusinessException("Không có bài nộp nào để xóa.");
            if (subs.stream().anyMatch(sub -> sub.getFinalScore() != null)) throw new BusinessException("Bài tập đã được chấm điểm, không thể xóa.");
            if (subId != null) {
                Submission target = submissions.findById(subId).orElseThrow(() -> new BusinessException("Không tìm thấy lần nộp."));
                if (!target.getStudent().getId().equals(s.getId())) throw new BusinessException("Bạn không có quyền xóa bài nộp này.");
                submissions.delete(target);
                List<Submission> rem = submissions.findByAssignmentAndStudentOrderByAttemptNumberAsc(a, s);
                for (int i = 0; i < rem.size(); i++) rem.get(i).setAttemptNumber(i + 1);
                submissions.saveAll(rem);
                ra.addFlashAttribute("msg", "Đã xóa lần nộp bài thành công.");
            } else {
                submissions.deleteAll(subs);
                ra.addFlashAttribute("msg", "Đã xóa toàn bộ bài đã nộp.");
            }
        } catch (Exception ex) { ra.addFlashAttribute("err", ex.getMessage()); }
        return "redirect:/sv/assignments?selectedId=" + id;
    }
}
