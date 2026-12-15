package vn.edu.uniportal.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.uniportal.domain.Student;
import vn.edu.uniportal.domain.User;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUser(User user);
    Optional<Student> findByCode(String code);
    boolean existsByCode(String code);
    List<Student> findAllByOrderByCodeAsc();
}
