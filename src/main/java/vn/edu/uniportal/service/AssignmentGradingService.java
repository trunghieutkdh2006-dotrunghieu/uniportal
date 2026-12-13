package vn.edu.uniportal.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uniportal.domain.*;
import vn.edu.uniportal.repo.*;
import java.time.*;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssignmentGradingService {
    private final AssignmentRepository assignmentRepo;
    private final SubmissionRepository submissionRepo;
    private final AssignmentExtensionRepository extensionRepo;
    private final CourseGradingPolicyRepository policyRepo;
    private final EnrollmentRepository enrollmentRepo;

    @Transactional
    public CourseGradingPolicy getOrCreatePolicy(CourseSection section) {
        return policyRepo.findBySection(section).orElseGet(() -> {
            CourseGradingPolicy p = new CourseGradingPolicy();
            p.setSection(section);
            return policyRepo.save(p);
        });
    }

    public double calculatePenaltyPercent(Assignment a, Student s, LocalDateTime submittedAt) {
        LocalDateTime effectiveDue = extensionRepo.findByAssignmentAndStudent(a, s)
                .map(AssignmentExtension::getExtendedDueDate).orElse(a.getDueDate());
        if (!submittedAt.isAfter(effectiveDue.plusMinutes(a.getGracePeriodMinutes()))) return 0.0;
        long lateMinutes = Duration.between(effectiveDue, submittedAt).toMinutes();
        double units = "HOUR".equalsIgnoreCase(a.getPenaltyUnit())
                ? Math.ceil(lateMinutes / 60.0) : Math.ceil(lateMinutes / 1440.0);
        return Math.min(units * a.getPenaltyPercentPerUnit(), a.getMaxPenaltyPercent());
    }

    @Transactional
    public Submission submitAssignment(Long assignmentId, Student student, String content, LocalDateTime submitTime) {
        Assignment a = assignmentRepo.findById(assignmentId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy bài tập."));
        LocalDateTime now = submitTime != null ? submitTime : LocalDateTime.now();
        boolean hasExt = extensionRepo.findByAssignmentAndStudent(a, student)
                .map(ext -> !now.isAfter(ext.getExtendedDueDate())).orElse(false);
        if (!hasExt && a.getCutoffDate() != null && now.isAfter(a.getCutoffDate()))
            throw new BusinessException("Đã quá hạn đóng cổng nộp bài.");
        int count = submissionRepo.countByAssignmentAndStudent(a, student);
        if (count >= a.getMaxAttempts())
            throw new BusinessException("Bạn đã sử dụng hết " + a.getMaxAttempts() + " lần nộp.");
        Submission sub = new Submission();
        sub.setAssignment(a); sub.setStudent(student);
        sub.setAttemptNumber(count + 1); sub.setSubmittedAt(now);
        sub.setContent(content); sub.setPenaltyApplied(calculatePenaltyPercent(a, student, now));
        return submissionRepo.save(sub);
    }

    @Transactional
    public Submission gradeSubmission(Long submissionId, double rawScore, String feedback) {
        Submission sub = submissionRepo.findById(submissionId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy bài nộp."));
        Assignment a = sub.getAssignment();
        if (rawScore < 0 || rawScore > a.getMaxScore())
            throw new BusinessException("Điểm gốc phải từ 0 đến " + a.getMaxScore());
        double penalty = calculatePenaltyPercent(a, sub.getStudent(), sub.getSubmittedAt());
        double afterPenalty = ((rawScore / a.getMaxScore()) * 10.0) * (100.0 - penalty) / 100.0;
        sub.setRawScore(rawScore); sub.setPenaltyApplied(penalty);
        sub.setFinalScore(Math.round(afterPenalty * 100.0) / 100.0);
        sub.setFeedback(feedback);
        Submission saved = submissionRepo.save(sub);
        recalculateStudentSectionProcessScore(a.getSection(), sub.getStudent());
        return saved;
    }

    public Double resolveAssignmentScore(Assignment a, Student s) {
        List<Submission> subs = submissionRepo.findByAssignmentAndStudentOrderByAttemptNumberAsc(a, s)
                .stream().filter(sub -> sub.getFinalScore() != null).toList();
        if (subs.isEmpty()) return null;
        return switch (a.getAttemptSelectionRule().toUpperCase()) {
            case "LATEST" -> subs.get(subs.size() - 1).getFinalScore();
            case "AVERAGE" -> subs.stream().mapToDouble(Submission::getFinalScore).average().orElse(0.0);
            default -> subs.stream().mapToDouble(Submission::getFinalScore).max().orElse(0.0);
        };
    }

    public double applyRounding(double raw, String rule) {
        if ("HALF_POINT".equalsIgnoreCase(rule)) return Math.round(raw * 2.0) / 2.0;
        if ("TWO_DECIMALS".equalsIgnoreCase(rule)) return Math.round(raw * 100.0) / 100.0;
        return Math.round(raw * 10.0) / 10.0;
    }

    @Transactional
    public void recalculateStudentSectionProcessScore(CourseSection section, Student student) {
        List<Assignment> list = assignmentRepo.findBySectionOrderByDueDateAsc(section);
        double sum = 0.0, totalW = 0.0;
        boolean hasGraded = false;
        for (Assignment a : list) {
            Double sc = resolveAssignmentScore(a, student);
            totalW += a.getWeight();
            if (sc != null) { sum += sc * a.getWeight(); hasGraded = true; }
        }
        if (!hasGraded || totalW <= 0) return;
        double proc = applyRounding(sum / totalW, getOrCreatePolicy(section).getRoundingRule());
        enrollmentRepo.findByStudentAndSection(student, section).ifPresent(enr -> {
            enr.setMidterm(proc);
            enrollmentRepo.save(enr);
        });
    }

    public GradeEvaluation evaluateEnrollment(Enrollment enr) {
        CourseGradingPolicy p = getOrCreatePolicy(enr.getSection());
        if (enr.getMidterm() == null || enr.getFinalScore() == null)
            return new GradeEvaluation(null, "—", false, "Chưa đủ điểm thành phần");
        double total = applyRounding((enr.getMidterm() * p.getProcessWeight() + enr.getFinalScore() * p.getFinalWeight()) / 100.0, p.getRoundingRule());
        boolean failedMin = enr.getFinalScore() < p.getMinFinalScore();
        boolean passed = !failedMin && total >= p.getPassThreshold();
        String letter = (failedMin || total < 4.0) ? "F" : total >= 8.5 ? "A" : total >= 7.0 ? "B" : total >= 5.5 ? "C" : "D";
        String note = failedMin ? "Không đạt (Điểm cuối kỳ dưới mức liệt " + p.getMinFinalScore() + ")"
                : (passed ? "Đạt học phần" : "Không đạt (Tổng kết dưới " + p.getPassThreshold() + ")");
        return new GradeEvaluation(total, letter, passed, note);
    }

    @lombok.Getter @lombok.AllArgsConstructor
    public static class GradeEvaluation {
        private final Double total;
        private final String letter;
        private final boolean passed;
        private final String note;
    }
}
