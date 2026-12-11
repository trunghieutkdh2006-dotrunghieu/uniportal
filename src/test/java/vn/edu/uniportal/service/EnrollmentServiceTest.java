package vn.edu.uniportal.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.uniportal.domain.*;
import vn.edu.uniportal.repo.CourseSectionRepository;
import vn.edu.uniportal.repo.EnrollmentRepository;
import vn.edu.uniportal.repo.SemesterRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit test cho nghiệp vụ đăng ký / hủy học phần (EnrollmentService).
 * Các ca TC01–TC10 khớp với bảng 3.3 trong báo cáo. Repository được giả lập bằng Mockito,
 * không dùng cơ sở dữ liệu thật.
 */
@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock SemesterRepository semesters;
    @Mock CourseSectionRepository sections;
    @Mock EnrollmentRepository enrollments;

    private EnrollmentService service;
    private Semester openSemester;
    private Student student;

    @BeforeEach
    void setUp() {
        service = new EnrollmentService(semesters, sections, enrollments);
        openSemester = semester(1L, LocalDate.now().minusDays(1), LocalDate.now().plusDays(10), 24);
        student = new Student();
        student.setId(100L);
    }

    // ---------- helpers ----------
    private Semester semester(Long id, LocalDate start, LocalDate end, int maxCredits) {
        Semester s = new Semester();
        s.setId(id);
        s.setCode("2026-1");
        s.setRegStart(start);
        s.setRegEnd(end);
        s.setMaxCredits(maxCredits);
        s.setMinCredits(14);
        s.setActive(true);
        return s;
    }

    private Subject subject(Long id, String code, int credits, Subject prereq) {
        Subject sub = new Subject();
        sub.setId(id);
        sub.setCode(code);
        sub.setName("Học phần " + code);
        sub.setCredits(credits);
        sub.setPrerequisite(prereq);
        return sub;
    }

    private CourseSection section(Long id, String code, Subject sub, Semester sem,
                                  int day, int from, int to, int capacity) {
        CourseSection c = new CourseSection();
        c.setId(id);
        c.setCode(code);
        c.setSubject(sub);
        c.setSemester(sem);
        c.setDayOfWeek(day);
        c.setStartPeriod(from);
        c.setEndPeriod(to);
        c.setCapacity(capacity);
        return c;
    }

    private Enrollment enrollment(Long id, Student st, CourseSection sec) {
        Enrollment e = new Enrollment();
        e.setId(id);
        e.setStudent(st);
        e.setSection(sec);
        e.setStatus(EnrollmentStatus.REGISTERED);
        return e;
    }

    private void stubActiveSemester(Semester sem) {
        when(semesters.findFirstByActiveTrue()).thenReturn(Optional.of(sem));
    }

    // ---------- TC01 ----------
    @Test
    @DisplayName("TC01: đăng ký ngoài đợt đăng ký bị từ chối")
    void tc01_registrationClosed() {
        Semester closed = semester(1L, LocalDate.now().minusDays(30), LocalDate.now().minusDays(1), 24);
        stubActiveSemester(closed);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(student, 10L));
        assertEquals("Hiện không nằm trong đợt đăng ký học phần.", ex.getMessage());
        verify(enrollments, never()).save(any());
    }

    // ---------- TC02 ----------
    @Test
    @DisplayName("TC02: đăng ký lại đúng lớp đã đăng ký bị từ chối")
    void tc02_sameSectionTwice() {
        stubActiveSemester(openSemester);
        Subject sub = subject(1L, "INT1001", 3, null);
        CourseSection sec = section(10L, "INT1001-01", sub, openSemester, 2, 1, 3, 60);
        when(sections.findByIdForUpdate(10L)).thenReturn(Optional.of(sec));
        when(enrollments.findActive(student, EnrollmentStatus.REGISTERED, openSemester))
                .thenReturn(List.of(enrollment(1L, student, sec)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(student, 10L));
        assertEquals("Bạn đã đăng ký lớp học phần này.", ex.getMessage());
    }

    // ---------- TC03 ----------
    @Test
    @DisplayName("TC03: đăng ký học phần đã có ở lớp khác bị từ chối")
    void tc03_sameSubjectOtherSection() {
        stubActiveSemester(openSemester);
        Subject sub = subject(1L, "INT1001", 3, null);
        CourseSection registered = section(11L, "INT1001-01", sub, openSemester, 4, 1, 3, 60);
        CourseSection wanted = section(12L, "INT1001-02", sub, openSemester, 6, 1, 3, 60);
        when(sections.findByIdForUpdate(12L)).thenReturn(Optional.of(wanted));
        when(enrollments.findActive(student, EnrollmentStatus.REGISTERED, openSemester))
                .thenReturn(List.of(enrollment(1L, student, registered)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(student, 12L));
        assertEquals("Bạn đã đăng ký học phần này ở lớp INT1001-01.", ex.getMessage());
    }

    // ---------- TC04 ----------
    @Test
    @DisplayName("TC04: trùng thứ và tiết học bị từ chối")
    void tc04_timeConflict() {
        stubActiveSemester(openSemester);
        CourseSection registered = section(11L, "INT1002-01", subject(2L, "INT1002", 3, null),
                openSemester, 2, 1, 3, 60);
        CourseSection wanted = section(12L, "INT1003-01", subject(3L, "INT1003", 3, null),
                openSemester, 2, 2, 4, 60);
        when(sections.findByIdForUpdate(12L)).thenReturn(Optional.of(wanted));
        when(enrollments.findActive(student, EnrollmentStatus.REGISTERED, openSemester))
                .thenReturn(List.of(enrollment(1L, student, registered)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(student, 12L));
        assertEquals("Trùng lịch học với lớp INT1002-01.", ex.getMessage());
    }

    // ---------- TC05 ----------
    @Test
    @DisplayName("TC05: vượt tín chỉ tối đa bị từ chối")
    void tc05_creditLimit() {
        stubActiveSemester(openSemester); // maxCredits = 24
        CourseSection heavy = section(11L, "BIG-01", subject(2L, "BIG", 22, null),
                openSemester, 4, 1, 3, 60);
        CourseSection wanted = section(12L, "NEW-01", subject(3L, "NEW", 3, null),
                openSemester, 2, 1, 3, 60);
        when(sections.findByIdForUpdate(12L)).thenReturn(Optional.of(wanted));
        when(enrollments.findActive(student, EnrollmentStatus.REGISTERED, openSemester))
                .thenReturn(List.of(enrollment(1L, student, heavy)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(student, 12L));
        assertEquals("Vượt quá số tín chỉ tối đa cho phép (24).", ex.getMessage());
    }

    // ---------- TC06 ----------
    @Test
    @DisplayName("TC06: lớp đã đủ sĩ số bị từ chối")
    void tc06_classFull() {
        stubActiveSemester(openSemester);
        CourseSection full = section(12L, "INT1004-01", subject(4L, "INT1004", 3, null),
                openSemester, 3, 1, 3, 1);
        when(sections.findByIdForUpdate(12L)).thenReturn(Optional.of(full));
        when(enrollments.findActive(student, EnrollmentStatus.REGISTERED, openSemester))
                .thenReturn(List.of());
        when(enrollments.countBySectionAndStatus(full, EnrollmentStatus.REGISTERED)).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(student, 12L));
        assertEquals("Lớp học phần đã đủ sĩ số.", ex.getMessage());
    }

    // ---------- TC07 ----------
    @Test
    @DisplayName("TC07: chưa đạt môn tiên quyết bị từ chối")
    void tc07_prerequisiteNotPassed() {
        stubActiveSemester(openSemester);
        Subject prereq = subject(5L, "INT1001", 3, null);
        CourseSection adv = section(12L, "INT1005-01", subject(6L, "INT1005", 3, prereq),
                openSemester, 5, 1, 3, 60);
        when(sections.findByIdForUpdate(12L)).thenReturn(Optional.of(adv));
        when(enrollments.findActive(student, EnrollmentStatus.REGISTERED, openSemester))
                .thenReturn(List.of());
        when(enrollments.countBySectionAndStatus(adv, EnrollmentStatus.REGISTERED)).thenReturn(0L);
        when(enrollments.countPassed(student, prereq)).thenReturn(0L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(student, 12L));
        assertEquals("Chưa hoàn thành học phần tiên quyết: Học phần INT1001.", ex.getMessage());
    }

    // ---------- TC08 ----------
    @Test
    @DisplayName("TC08: đăng ký hợp lệ tạo bản ghi REGISTERED")
    void tc08_validRegistration() {
        stubActiveSemester(openSemester);
        CourseSection ok = section(12L, "INT1006-01", subject(7L, "INT1006", 3, null),
                openSemester, 6, 1, 3, 60);
        when(sections.findByIdForUpdate(12L)).thenReturn(Optional.of(ok));
        when(enrollments.findActive(student, EnrollmentStatus.REGISTERED, openSemester))
                .thenReturn(List.of());
        when(enrollments.countBySectionAndStatus(ok, EnrollmentStatus.REGISTERED)).thenReturn(0L);
        when(enrollments.findByStudentAndSection(student, ok)).thenReturn(Optional.empty());
        when(enrollments.save(any(Enrollment.class))).thenAnswer(inv -> inv.getArgument(0));

        Enrollment saved = service.register(student, 12L);

        assertEquals(EnrollmentStatus.REGISTERED, saved.getStatus());
        assertSame(student, saved.getStudent());
        assertSame(ok, saved.getSection());
        assertNotNull(saved.getRegisteredAt());
    }

    // ---------- TC09 ----------
    @Test
    @DisplayName("TC09: hủy đăng ký ngoài đợt đăng ký bị từ chối")
    void tc09_cancelOutsideWindow() {
        CourseSection sec = section(12L, "INT1007-01", subject(8L, "INT1007", 3, null),
                openSemester, 2, 1, 3, 60);
        Enrollment mine = enrollment(20L, student, sec);
        when(enrollments.findById(20L)).thenReturn(Optional.of(mine));
        Semester closed = semester(1L, LocalDate.now().minusDays(30), LocalDate.now().minusDays(1), 24);
        stubActiveSemester(closed);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.cancel(student, 20L));
        assertEquals("Đã hết thời gian hủy học phần.", ex.getMessage());
        assertEquals(EnrollmentStatus.REGISTERED, mine.getStatus());
    }

    // ---------- TC10 ----------
    @Test
    @DisplayName("TC10: không hủy được đăng ký của sinh viên khác")
    void tc10_cancelOthersEnrollment() {
        Student other = new Student();
        other.setId(999L);
        CourseSection sec = section(12L, "INT1008-01", subject(9L, "INT1008", 3, null),
                openSemester, 2, 1, 3, 60);
        when(enrollments.findById(21L)).thenReturn(Optional.of(enrollment(21L, other, sec)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.cancel(student, 21L));
        assertEquals("Không tìm thấy đăng ký học phần.", ex.getMessage());
        verify(enrollments, never()).save(any());
    }

    // ---------- Hủy hợp lệ (bổ sung cho US04) ----------
    @Test
    @DisplayName("Hủy hợp lệ chuyển trạng thái sang CANCELLED và giữ bản ghi")
    void cancelValid() {
        CourseSection sec = section(12L, "INT1009-01", subject(10L, "INT1009", 3, null),
                openSemester, 2, 1, 3, 60);
        Enrollment mine = enrollment(22L, student, sec);
        when(enrollments.findById(22L)).thenReturn(Optional.of(mine));
        stubActiveSemester(openSemester);

        service.cancel(student, 22L);

        assertEquals(EnrollmentStatus.CANCELLED, mine.getStatus());
        verify(enrollments).save(mine);
    }
}
