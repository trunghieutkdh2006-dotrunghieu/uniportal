package vn.edu.uniportal.repo;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.uniportal.domain.*;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findBySectionOrderByDueDateAsc(CourseSection section);
    List<Assignment> findBySectionInOrderByDueDateAsc(List<CourseSection> sections);
}
