package vn.edu.uniportal.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.uniportal.domain.Major;

import java.util.List;

public interface MajorRepository extends JpaRepository<Major, Long> {
    List<Major> findAllByOrderByNameAsc();
}
