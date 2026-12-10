package vn.edu.uniportal.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.uniportal.domain.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
