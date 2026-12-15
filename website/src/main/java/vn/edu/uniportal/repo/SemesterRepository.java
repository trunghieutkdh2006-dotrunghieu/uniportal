package vn.edu.uniportal.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.uniportal.domain.Semester;

import java.util.List;
import java.util.Optional;

public interface SemesterRepository extends JpaRepository<Semester, Long> {
    Optional<Semester> findFirstByActiveTrue();
    List<Semester> findAllByOrderByCodeDesc();
}
