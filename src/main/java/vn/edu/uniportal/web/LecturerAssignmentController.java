package vn.edu.uniportal.web;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.http.*;
import org.springframework.ui.Model;
import java.nio.charset.StandardCharsets;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.*;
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
    private final SemesterRepository semesters;
    private final CourseSectionRepository sections;
    private final EnrollmentRepository enrollments;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final AssignmentGradingService gradingService;

    @Getter @AllArgsConstructor
    public static class AssignmentRow {
        private final Assignment assignment;
        private final List<Submission> submissions;
        private final int submittedStudents;
        private final int totalStudents;
        private final int gradedCount;
        private final int pendingCount;
        private final int progressPercent;
        private final Double avgScore;
        private final String statusCode; // PENDING | GRADING | COMPLETED | NO_SUB
        private final String statusLabel;
    }

    @GetMapping
    public String list(@RequestParam(required = false) Long sectionId,
                       @RequestParam(defaultValue = "ALL") String status,
                       @RequestParam(defaultValue = "LIST") String tab,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false) Long selectedAssignmentId,
                       @RequestParam(required = false) Long selectedSubId,
                       Principal p, Model model) {
        if (p == null) return "redirect:/login";
        Lecturer gv = current.lecturer(p);
        if (gv == null) return "redirect:/login";

        List<CourseSection> mySections = sections.findAll().stream()
                .filter(s -> s.getLecturer() != null && s.getLecturer().getId().equals(gv.getId()))
                .toList();

        List<Assignment> allAssignments = mySections.isEmpty() ? List.of() : assignments.findBySectionInOrderByDueDateAsc(mySections);
        List<AssignmentRow> allRows = new ArrayList<>();
        Set<Long> activeSectionIds = new HashSet<>();
        int totalPendingSubs = 0, totalGradedSubs = 0, totalExpectedSubs = 0;

        for (Assignment a : allAssignments) {
            List<Submission> subs = submissions.findByAssignmentOrderByStudentIdAscAttemptNumberAsc(a);
            int totalStu = (int) enrollments.findAll().stream()
                    .filter(e -> e.getSection().getId().equals(a.getSection().getId()) && e.getStatus() == EnrollmentStatus.REGISTERED)
                    .count();
            int subStu = (int) subs.stream().map(s -> s.getStudent().getId()).distinct().count();
            if (subStu > 0) activeSectionIds.add(a.getSection().getId());

            int graded = (int) subs.stream().filter(s -> s.getFinalScore() != null).count();
            int pending = subs.size() - graded;
            totalPendingSubs += pending;
            totalGradedSubs += graded;
            totalExpectedSubs += Math.max(totalStu, subs.size());

            double sum = subs.stream().filter(s -> s.getFinalScore() != null).mapToDouble(Submission::getFinalScore).sum();
            Double avg = graded > 0 ? Math.round((sum / graded) * 10.0) / 10.0 : null;
            int pct = subs.isEmpty() ? 0 : (int) Math.round((graded * 100.0) / subs.size());

            String stCode, stLabel;
            if (subs.isEmpty()) {
                stCode = "NO_SUB"; stLabel = "Chưa có bài nộp";
            } else if (graded == 0) {
                stCode = "PENDING"; stLabel = "Chờ chấm (" + pending + " bài)";
            } else if (pending > 0) {
                stCode = "GRADING"; stLabel = "Đang chấm (" + graded + "/" + subs.size() + ")";
            } else {
                stCode = "COMPLETED"; stLabel = "Hoàn thành (" + graded + "/" + subs.size() + ")";
            }
            allRows.add(new AssignmentRow(a, subs, subStu, totalStu, graded, pending, pct, avg, stCode, stLabel));
        }

        List<AssignmentRow> filtered = allRows.stream().filter(r -> {
            if (sectionId != null && !r.getAssignment().getSection().getId().equals(sectionId)) return false;
            if (!"ALL".equals(status) && !status.equals(r.getStatusCode())) return false;
            if (q != null && !q.isBlank()) {
                String kw = q.toLowerCase();
                return r.getAssignment().getTitle().toLowerCase().contains(kw)
                        || r.getAssignment().getSection().getCode().toLowerCase().contains(kw);
            }
            return true;
        }).toList();

        AssignmentRow selectedRow = filtered.isEmpty() ? null : filtered.get(0);
        if (selectedAssignmentId != null) {
            for (AssignmentRow r : allRows) {
                if (r.getAssignment().getId().equals(selectedAssignmentId)) { selectedRow = r; break; }
            }
        }

        Submission activeSub = null;
        Submission nextSub = null;
        if (selectedRow != null && !selectedRow.getSubmissions().isEmpty()) {
            List<Submission> sList = selectedRow.getSubmissions();
            activeSub = sList.get(0);
            if (selectedSubId != null) {
                for (int i = 0; i < sList.size(); i++) {
                    if (sList.get(i).getId().equals(selectedSubId)) {
                        activeSub = sList.get(i);
                        if (i + 1 < sList.size()) nextSub = sList.get(i + 1);
                        break;
                    }
                }
            } else if (sList.size() > 1) {
                nextSub = sList.get(1);
            }
        }

        int overallPct = totalExpectedSubs > 0 ? (int) Math.round((totalGradedSubs * 100.0) / totalExpectedSubs) : 0;

        model.addAttribute("lecturer", gv);
        model.addAttribute("activeSem", semesters.findFirstByActiveTrue().orElse(null));
        model.addAttribute("mySections", mySections);
        model.addAttribute("items", filtered);
        model.addAttribute("selectedRow", selectedRow);
        model.addAttribute("activeSub", activeSub);
        model.addAttribute("nextSub", nextSub);
        model.addAttribute("sectionId", sectionId);
        model.addAttribute("status", status);
        model.addAttribute("tab", tab);
        model.addAttribute("q", q);
        model.addAttribute("openCount", allAssignments.size());
        model.addAttribute("activeClassCount", activeSectionIds.size());
        model.addAttribute("pendingSubsCount", totalPendingSubs);
        model.addAttribute("gradedSubsCount", totalGradedSubs);
        model.addAttribute("totalExpectedSubs", totalExpectedSubs);
        model.addAttribute("overallPct", overallPct);
        model.addAttribute("active", "assignments");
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
                         @RequestParam(required = false) MultipartFile attachment,
                         RedirectAttributes ra) {
        CourseSection sec = sections.findById(sectionId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy lớp học phần."));
        Assignment a = new Assignment();
        a.setSection(sec);
        a.setTitle(title);
        String finalDesc = description != null ? description.trim() : "";
        try {
            if (attachment != null && !attachment.isEmpty()) {
                Path dir = Paths.get("uploads/assignments");
                Files.createDirectories(dir);
                String fname = System.currentTimeMillis() + "_" + attachment.getOriginalFilename();
                Files.copy(attachment.getInputStream(), dir.resolve(fname), StandardCopyOption.REPLACE_EXISTING);
                finalDesc = (finalDesc.isEmpty() ? "" : finalDesc + "\n") + "[Đề bài đính kèm: " + attachment.getOriginalFilename() + "]";
            }
        } catch (Exception ignored) {}
        a.setDescription(finalDesc);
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
                        @RequestParam(required = false) Long nextSubId,
                        RedirectAttributes ra) {
        try {
            Submission sub = gradingService.gradeSubmission(id, rawScore, feedback);
ra.addFlashAttribute("msg", "Đã chấm điểm (Gốc: " + rawScore + " → Thực nhận: " + sub.getFinalScore() + ").");
String redirect = "redirect:/gv/assignments?selectedAssignmentId=" + sub.getAssignment().getId();
if (nextSubId != null) redirect += "&selectedSubId=" + nextSubId;
return redirect;
} catch (BusinessException ex) {
ra.addFlashAttribute("err", ex.getMessage());
return "redirect:/gv/assignments";
}
}

    @GetMapping("/stats")
    public String stats(@RequestParam(required = false) Long sectionId,
                        Principal p, Model model) {
        if (p == null) return "redirect:/login";
        Lecturer gv = current.lecturer(p);
        if (gv == null) return "redirect:/login";

        List<CourseSection> mySections = sections.findAll().stream()
                .filter(sec -> sec.getLecturer() != null && sec.getLecturer().getId().equals(gv.getId()))
                .toList();

        List<CourseSection> targetSections = (sectionId != null)
                ? mySections.stream().filter(sec -> sec.getId().equals(sectionId)).toList()
                : mySections;

        List<Assignment> list = targetSections.isEmpty() ? List.of() : assignments.findBySectionInOrderByDueDateAsc(targetSections);
        List<Enrollment> allEnrs = enrollments.findAll();

        int totalExpected = 0, totalSubmitted = 0, totalGraded = 0, totalLate = 0;
        int b1 = 0, b2 = 0, b3 = 0, b4 = 0, b5 = 0;
        List<Double> gradedScores = new ArrayList<>();
        List<Map<String, Object>> assignmentStats = new ArrayList<>();
        List<Map<String, Object>> classProgress = new ArrayList<>();
        Set<String> lateSections = new LinkedHashSet<>();

        for (CourseSection sec : targetSections) {
            int secStu = (int) allEnrs.stream()
                    .filter(e -> e.getSection().getId().equals(sec.getId()) && e.getStatus() == EnrollmentStatus.REGISTERED)
                    .count();
            List<Assignment> secAssigns = list.stream().filter(a -> a.getSection().getId().equals(sec.getId())).toList();
            int secExpected = secStu * secAssigns.size();
            int secSub = 0;
            for (Assignment a : secAssigns) {
                secSub += (int) submissions.findByAssignmentOrderByStudentIdAscAttemptNumberAsc(a).stream()
                        .map(sub -> sub.getStudent().getId()).distinct().count();
            }
            int pct = secExpected > 0 ? (int) Math.round(secSub * 100.0 / secExpected) : 0;
            Map<String, Object> cp = new HashMap<>();
            cp.put("code", sec.getCode());
            cp.put("name", sec.getSubject() != null ? sec.getSubject().getName() : "");
            cp.put("sub", secSub);
            cp.put("expected", secExpected);
            cp.put("pct", pct);
            classProgress.add(cp);
        }

        for (Assignment a : list) {
            int stuCount = (int) allEnrs.stream()
                    .filter(e -> e.getSection().getId().equals(a.getSection().getId()) && e.getStatus() == EnrollmentStatus.REGISTERED)
                    .count();
            List<Submission> subs = submissions.findByAssignmentOrderByStudentIdAscAttemptNumberAsc(a);
            Map<Long, Submission> latestByStu = new LinkedHashMap<>();
            for (Submission sub : subs) latestByStu.put(sub.getStudent().getId(), sub);

            int subCount = latestByStu.size();
            int lateCount = 0, onTimeCount = 0, gradedCount = 0;
            double sumScore = 0;
            for (Submission sub : latestByStu.values()) {
                boolean isLate = a.getDueDate() != null && sub.getSubmittedAt().isAfter(a.getDueDate().plusMinutes(a.getGracePeriodMinutes()));
                if (isLate) { lateCount++; lateSections.add(a.getSection().getCode()); }
                else onTimeCount++;
                if (sub.getFinalScore() != null) {
                    gradedCount++;
                    double sc = sub.getFinalScore();
                    sumScore += sc;
                    gradedScores.add(sc);
                    if (sc < 5.0) b1++;
                    else if (sc < 6.5) b2++;
                    else if (sc < 8.0) b3++;
                    else if (sc <= 9.0) b4++;
                    else b5++;
                }
            }
            totalExpected += Math.max(stuCount, subCount);
            totalSubmitted += subCount;
            totalGraded += gradedCount;
            totalLate += lateCount;

            int subPct = stuCount > 0 ? (int) Math.round(subCount * 100.0 / stuCount) : (subCount > 0 ? 100 : 0);
            Map<String, Object> row = new HashMap<>();
            row.put("code", a.getSection().getCode());
            row.put("title", a.getTitle());
            row.put("stuCount", stuCount);
            row.put("subCount", subCount);
            row.put("subPct", subPct);
            row.put("onTimeCount", onTimeCount);
            row.put("lateCount", lateCount);
            row.put("gradedCount", gradedCount);
            row.put("avg", gradedCount > 0 ? String.format("%.2f", sumScore / gradedCount) : "--");
            assignmentStats.add(row);
        }

        Collections.sort(gradedScores);
        double avgGpa = gradedScores.isEmpty() ? 0.0 : gradedScores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double maxSc = gradedScores.isEmpty() ? 0.0 : gradedScores.get(gradedScores.size() - 1);
        double minSc = gradedScores.isEmpty() ? 0.0 : gradedScores.get(0);
        double medSc = gradedScores.isEmpty() ? 0.0 : gradedScores.get(gradedScores.size() / 2);

        int totalScored = gradedScores.size();
        int[] counts = {b1, b2, b3, b4, b5};
        int[] barHeights = new int[5];
        String[] barPcts = new String[5];
        for (int i = 0; i < 5; i++) {
            barHeights[i] = totalScored > 0 ? Math.max(12, (int) Math.round(counts[i] * 130.0 / totalScored)) : 12;
            barPcts[i] = totalScored > 0 ? String.format("%.1f%%", counts[i] * 100.0 / totalScored) : "0%";
        }

        model.addAttribute("lecturer", gv);
        model.addAttribute("activeSem", semesters.findFirstByActiveTrue().orElse(null));
        model.addAttribute("mySections", mySections);
        model.addAttribute("sectionId", sectionId);
        model.addAttribute("subRate", totalExpected > 0 ? String.format("%.1f%%", totalSubmitted * 100.0 / totalExpected) : "0%");
        model.addAttribute("totalGraded", totalGraded);
        model.addAttribute("totalSubmitted", totalSubmitted);
        model.addAttribute("pendingGrade", Math.max(0, totalSubmitted - totalGraded));
        model.addAttribute("gradedRate", totalSubmitted > 0 ? String.format("%.1f%%", totalGraded * 100.0 / totalSubmitted) : "0%");
        model.addAttribute("avgGpa", gradedScores.isEmpty() ? "--" : String.format("%.2f", avgGpa));
        model.addAttribute("totalLate", totalLate);
        model.addAttribute("lateRate", totalSubmitted > 0 ? String.format("%.1f%%", totalLate * 100.0 / totalSubmitted) : "0%");
        model.addAttribute("onTimeRate", totalSubmitted > 0 ? String.format("%.1f%%", (totalSubmitted - totalLate) * 100.0 / totalSubmitted) : "100%");
        model.addAttribute("counts", counts);
        model.addAttribute("barHeights", barHeights);
        model.addAttribute("barPcts", barPcts);
        model.addAttribute("maxSc", gradedScores.isEmpty() ? "--" : String.format("%.1f", maxSc));
        model.addAttribute("minSc", gradedScores.isEmpty() ? "--" : String.format("%.1f", minSc));
        model.addAttribute("medSc", gradedScores.isEmpty() ? "--" : String.format("%.1f", medSc));
        model.addAttribute("classProgress", classProgress);
        model.addAttribute("assignmentStats", assignmentStats);
        model.addAttribute("lateSectionsText", lateSections.isEmpty() ? "Không có lớp trễ hạn" : String.join(", ", lateSections));
        model.addAttribute("notSubmittedTotal", Math.max(0, totalExpected - totalSubmitted));
        model.addAttribute("active", "assignments");
        return "lecturer/assignment-stats";
    }


    @GetMapping("/stats/export")
    public Object exportStats(@RequestParam(required = false) Long sectionId,
                              @RequestParam(defaultValue = "EXCEL") String format,
                              Principal p, Model model) {
        if (p == null) return "redirect:/login";
        Lecturer gv = current.lecturer(p);
        if (gv == null) return "redirect:/login";

        List<CourseSection> mySections = sections.findAll().stream()
                .filter(sec -> sec.getLecturer() != null && sec.getLecturer().getId().equals(gv.getId()))
                .toList();
        List<CourseSection> targetSections = (sectionId != null)
                ? mySections.stream().filter(sec -> sec.getId().equals(sectionId)).toList()
                : mySections;

        List<Assignment> list = targetSections.isEmpty() ? List.of() : assignments.findBySectionInOrderByDueDateAsc(targetSections);
        List<Enrollment> allEnrs = enrollments.findAll();

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Assignment a : list) {
            int stuCount = (int) allEnrs.stream()
                    .filter(e -> e.getSection().getId().equals(a.getSection().getId()) && e.getStatus() == EnrollmentStatus.REGISTERED)
                    .count();
            List<Submission> subs = submissions.findByAssignmentOrderByStudentIdAscAttemptNumberAsc(a);
            Map<Long, Submission> latest = new LinkedHashMap<>();
            for (Submission sub : subs) latest.put(sub.getStudent().getId(), sub);

            int subCount = latest.size();
            int lateCount = 0, onTimeCount = 0, gradedCount = 0;
            double sumScore = 0;
            for (Submission sub : latest.values()) {
                boolean isLate = a.getDueDate() != null && sub.getSubmittedAt().isAfter(a.getDueDate().plusMinutes(a.getGracePeriodMinutes()));
                if (isLate) lateCount++; else onTimeCount++;
                if (sub.getFinalScore() != null) { gradedCount++; sumScore += sub.getFinalScore(); }
            }
            Map<String, Object> r = new HashMap<>();
            r.put("code", a.getSection().getCode());
            r.put("subject", a.getSection().getSubject() != null ? a.getSection().getSubject().getName() : "");
            r.put("title", a.getTitle());
            r.put("stuCount", stuCount);
            r.put("subCount", subCount);
            r.put("onTimeCount", onTimeCount);
            r.put("lateCount", lateCount);
            r.put("gradedCount", gradedCount);
            r.put("avg", gradedCount > 0 ? String.format("%.2f", sumScore / gradedCount) : "--");
            rows.add(r);
        }

        String scopeLabel = (sectionId != null && !targetSections.isEmpty())
                ? targetSections.get(0).getCode() + " - " + (targetSections.get(0).getSubject() != null ? targetSections.get(0).getSubject().getName() : "")
                : "Tat_ca_lop_hoc_phan";

        if ("PDF".equalsIgnoreCase(format)) {
            model.addAttribute("lecturer", gv);
            model.addAttribute("activeSem", semesters.findFirstByActiveTrue().orElse(null));
            model.addAttribute("scopeLabel", scopeLabel.replace("_", " "));
            model.addAttribute("rows", rows);
            return "lecturer/assignment-stats-pdf";
        }

        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("Mã lớp,Học phần,Tên bài tập,Sĩ số,Đã nộp,Đúng hạn,Nộp trễ,Đã chấm,Điểm TB\n");
        for (Map<String, Object> r : rows) {
            csv.append(String.format("\"%s\",\"%s\",\"%s\",%d,%d,%d,%d,%d,\"%s\"\n",
                    r.get("code"), r.get("subject"), String.valueOf(r.get("title")).replace("\"", "\"\""),
                    r.get("stuCount"), r.get("subCount"), r.get("onTimeCount"), r.get("lateCount"), r.get("gradedCount"), r.get("avg")));
        }
        byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=BaoCao_BaiTap_" + scopeLabel.replaceAll("[^a-zA-Z0-9_-]", "_") + ".csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bytes);
    }


    @PostMapping("/{id}/edit")
    public String edit(@PathVariable Long id,
                       @RequestParam Long sectionId,
                       @RequestParam String title,
                       @RequestParam(required = false) String description,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDate,
                       @RequestParam(defaultValue = "15") int gracePeriodMinutes,
                       @RequestParam(defaultValue = "10") double penaltyPercentPerUnit,
                       @RequestParam(defaultValue = "3") int maxAttempts,
                       RedirectAttributes ra) {
        try {
            Assignment a = assignments.findById(id)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy bài tập."));
            CourseSection sec = sections.findById(sectionId)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy lớp học phần."));
            a.setSection(sec);
            a.setTitle(title);
            a.setDescription(description);
            a.setDueDate(dueDate);
            a.setGracePeriodMinutes(gracePeriodMinutes);
            a.setPenaltyPercentPerUnit(penaltyPercentPerUnit);
            a.setMaxAttempts(maxAttempts);
            assignments.save(a);
            ra.addFlashAttribute("msg", "Đã cập nhật bài tập \"" + title + "\" thành công.");
        } catch (Exception ex) {
            ra.addFlashAttribute("err", ex.getMessage());
        }
        return "redirect:/gv/assignments";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            Assignment a = assignments.findById(id)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy bài tập."));
            List<Submission> subs = submissions.findByAssignmentOrderByStudentIdAscAttemptNumberAsc(a);
            if (!subs.isEmpty()) {
                submissions.deleteAll(subs);
            }
            assignments.delete(a);
            ra.addFlashAttribute("msg", "Đã xóa bài tập \"" + a.getTitle() + "\" thành công.");
        } catch (Exception ex) {
            ra.addFlashAttribute("err", "Không thể xóa bài tập: " + ex.getMessage());
        }
        return "redirect:/gv/assignments";
    }

}
