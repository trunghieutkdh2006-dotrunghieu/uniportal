package vn.edu.uniportal.repo;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.uniportal.domain.*;
import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByAssignmentAndStudentOrderByAttemptNumberAsc(Assignment assignment, Student student);
    List<Submission> findByAssignmentOrderByStudentIdAscAttemptNumberAsc(Assignment assignment);
    int countByAssignmentAndStudent(Assignment assignment, Student student);
}
