package vn.edu.uniportal.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.uniportal.domain.*;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @Query("select e from Enrollment e join fetch e.section sec join fetch sec.subject " +
           "where e.student = :student and e.status = :status and sec.semester = :semester " +
           "order by sec.dayOfWeek, sec.startPeriod")
    List<Enrollment> findActive(@Param("student") Student student,
                                @Param("status") EnrollmentStatus status,
                                @Param("semester") Semester semester);

    @Query("select e from Enrollment e join fetch e.section sec join fetch sec.subject join fetch e.student " +
           "where sec.lecturer = :lecturer and e.status = :status and sec.semester = :semester " +
           "order by e.registeredAt desc")
    List<Enrollment> findByLecturer(@Param("lecturer") Lecturer lecturer,
                                    @Param("status") EnrollmentStatus status,
                                    @Param("semester") Semester semester);

    @Query("select e from Enrollment e join fetch e.student where e.section = :section and e.status = :status " +
           "order by e.student.code")
    List<Enrollment> findRoster(@Param("section") CourseSection section,
                                @Param("status") EnrollmentStatus status);

    @Query("select e from Enrollment e join fetch e.section sec join fetch sec.subject " +
           "where e.student = :student order by e.registeredAt desc")
    List<Enrollment> findHistory(@Param("student") Student student);

    @Query("select e from Enrollment e join fetch e.student join fetch e.section sec join fetch sec.subject " +
           "order by e.registeredAt desc")
    List<Enrollment> findAllWithDetails();

    long countBySectionAndStatus(CourseSection section, EnrollmentStatus status);

    Optional<Enrollment> findByStudentAndSection(Student student, CourseSection section);

    /** Số lần sinh viên đã đạt (tổng kết >= 4.0) học phần cho trước. */
    @Query("select count(e) from Enrollment e where e.student = :student and e.section.subject = :subject " +
           "and e.midterm is not null and e.finalScore is not null " +
           "and (e.midterm * 0.4 + e.finalScore * 0.6) >= 4")
    long countPassed(@Param("student") Student student, @Param("subject") Subject subject);

    @Query("select count(e) from Enrollment e where e.section.semester = :semester and e.status = :status")
    long countBySemester(@Param("semester") Semester semester, @Param("status") EnrollmentStatus status);

    @Query("select count(e) from Enrollment e where e.student = :student and e.status = :status")
    long countByStudent(@Param("student") Student student, @Param("status") EnrollmentStatus status);
    java.util.List<vn.edu.uniportal.domain.Enrollment> findByStudent(vn.edu.uniportal.domain.Student student);
}
