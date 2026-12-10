package vn.edu.uniportal.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uniportal.domain.*;
import vn.edu.uniportal.repo.CourseSectionRepository;
import vn.edu.uniportal.repo.EnrollmentRepository;
import vn.edu.uniportal.repo.SemesterRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Nghiệp vụ đăng ký / hủy học phần. Mọi điều kiện được kiểm tra trên dữ liệu MySQL thật:
 * thời gian đợt đăng ký, trùng học phần, trùng lịch, tín chỉ tối đa, sĩ số, học phần tiên quyết.
 */
@Service
public class EnrollmentService {

    private final SemesterRepository semesters;
    private final CourseSectionRepository sections;
    private final EnrollmentRepository enrollments;

    public EnrollmentService(SemesterRepository semesters,
                             CourseSectionRepository sections,
                             EnrollmentRepository enrollments) {
        this.semesters = semesters;
        this.sections = sections;
        this.enrollments = enrollments;
    }

    public Semester activeSemester() {
        return semesters.findFirstByActiveTrue()
                .orElseThrow(() -> new BusinessException("Chưa có học kỳ nào đang hoạt động."));
    }

    public boolean registrationOpen(Semester s) {
        if (s == null || !s.isActive()) return false;
        LocalDate today = LocalDate.now();
        return !today.isBefore(s.getRegStart()) && !today.isAfter(s.getRegEnd());
    }

    public int credits(List<Enrollment> list) {
        return list.stream().mapToInt(e -> e.getSection().getSubject().getCredits()).sum();
    }

    @Transactional
    public Enrollment register(Student student, Long sectionId) {
        Semester sem = activeSemester();
        if (!registrationOpen(sem)) {
            throw new BusinessException("Hiện không nằm trong đợt đăng ký học phần.");
        }
        // Khóa dòng lớp học phần để kiểm tra sĩ số an toàn khi nhiều sinh viên đăng ký cùng lúc.
        CourseSection sec = sections.findByIdForUpdate(sectionId)
                .orElseThrow(() -> new BusinessException("Lớp học phần không tồn tại."));
        if (!sec.getSemester().getId().equals(sem.getId())) {
            throw new BusinessException("Lớp học phần không thuộc học kỳ đang đăng ký.");
        }

        List<Enrollment> current = enrollments.findActive(student, EnrollmentStatus.REGISTERED, sem);
        for (Enrollment e : current) {
            CourseSection other = e.getSection();
            if (other.getId().equals(sec.getId())) {
                throw new BusinessException("Bạn đã đăng ký lớp học phần này.");
            }
            if (other.getSubject().getId().equals(sec.getSubject().getId())) {
                throw new BusinessException("Bạn đã đăng ký học phần này ở lớp " + other.getCode() + ".");
            }
            boolean sameDay = other.getDayOfWeek() == sec.getDayOfWeek();
            boolean overlap = other.getStartPeriod() <= sec.getEndPeriod()
                    && sec.getStartPeriod() <= other.getEndPeriod();
            if (sameDay && overlap) {
                throw new BusinessException("Trùng lịch học với lớp " + other.getCode() + ".");
            }
        }

        int total = credits(current) + sec.getSubject().getCredits();
        if (total > sem.getMaxCredits()) {
            throw new BusinessException("Vượt quá số tín chỉ tối đa cho phép (" + sem.getMaxCredits() + ").");
        }

        long registered = enrollments.countBySectionAndStatus(sec, EnrollmentStatus.REGISTERED);
        if (registered >= sec.getCapacity()) {
            throw new BusinessException("Lớp học phần đã đủ sĩ số.");
        }

        Subject pre = sec.getSubject().getPrerequisite();
        if (pre != null && enrollments.countPassed(student, pre) == 0) {
            throw new BusinessException("Chưa hoàn thành học phần tiên quyết: " + pre.getName() + ".");
        }

        Enrollment e = enrollments.findByStudentAndSection(student, sec).orElseGet(Enrollment::new);
        e.setStudent(student);
        e.setSection(sec);
        e.setStatus(EnrollmentStatus.REGISTERED);
        e.setRegisteredAt(LocalDateTime.now());
        return enrollments.save(e);
    }

    @Transactional
    public void cancel(Student student, Long enrollmentId) {
        Enrollment e = enrollments.findById(enrollmentId)
                .filter(x -> x.getStudent().getId().equals(student.getId()))
                .orElseThrow(() -> new BusinessException("Không tìm thấy đăng ký học phần."));
        Semester sem = activeSemester();
        if (!registrationOpen(sem)) {
            throw new BusinessException("Đã hết thời gian hủy học phần.");
        }
        if (!e.getSection().getSemester().getId().equals(sem.getId())) {
            throw new BusinessException("Chỉ có thể hủy học phần của học kỳ đang mở đăng ký.");
        }
        if (e.getStatus() != EnrollmentStatus.REGISTERED) {
            throw new BusinessException("Học phần này đã được hủy trước đó.");
        }
        e.setStatus(EnrollmentStatus.CANCELLED);
        enrollments.save(e);
    }
}
