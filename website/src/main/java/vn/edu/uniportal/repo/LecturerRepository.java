package vn.edu.uniportal.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.uniportal.domain.Lecturer;
import vn.edu.uniportal.domain.User;

import java.util.List;
import java.util.Optional;

public interface LecturerRepository extends JpaRepository<Lecturer, Long> {
    Optional<Lecturer> findByUser(User user);
    List<Lecturer> findAllByOrderByCodeAsc();
    boolean existsByCode(String code);
}
