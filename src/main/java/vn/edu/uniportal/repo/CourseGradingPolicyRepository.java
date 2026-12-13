package vn.edu.uniportal.repo;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.uniportal.domain.*;
import java.util.Optional;

public interface CourseGradingPolicyRepository extends JpaRepository<CourseGradingPolicy, Long> {
    Optional<CourseGradingPolicy> findBySection(CourseSection section);
}
