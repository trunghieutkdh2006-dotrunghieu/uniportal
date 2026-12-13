package vn.edu.uniportal.repo;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.uniportal.domain.*;
import java.util.Optional;

public interface AssignmentExtensionRepository extends JpaRepository<AssignmentExtension, Long> {
    Optional<AssignmentExtension> findByAssignmentAndStudent(Assignment assignment, Student student);
}
