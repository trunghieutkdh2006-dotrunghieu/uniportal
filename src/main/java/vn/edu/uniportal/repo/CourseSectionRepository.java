package vn.edu.uniportal.repo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.uniportal.domain.CourseSection;
import vn.edu.uniportal.domain.Lecturer;
import vn.edu.uniportal.domain.Semester;

import java.util.List;
import java.util.Optional;

public interface CourseSectionRepository extends JpaRepository<CourseSection, Long> {

    List<CourseSection> findBySemesterOrderByCodeAsc(Semester semester);

    List<CourseSection> findBySemesterAndLecturerOrderByDayOfWeekAscStartPeriodAsc(Semester semester, Lecturer lecturer);

    /** Khóa bi quan để kiểm tra sĩ số an toàn khi nhiều sinh viên cùng đăng ký. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from CourseSection s where s.id = :id")
    Optional<CourseSection> findByIdForUpdate(@Param("id") Long id);
}
