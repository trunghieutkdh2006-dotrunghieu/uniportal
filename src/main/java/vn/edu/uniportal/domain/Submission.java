package vn.edu.uniportal.domain;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "submissions", uniqueConstraints = @UniqueConstraint(columnNames = {"assignment_id", "student_id", "attempt_number"}))
@Getter @Setter @NoArgsConstructor
public class Submission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "assignment_id", nullable = false) private Assignment assignment;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) private Student student;
    @Column(name = "attempt_number", nullable = false) private int attemptNumber;
    @Column(nullable = false) private LocalDateTime submittedAt = LocalDateTime.now();
    @Column(columnDefinition = "TEXT") private String content;
    private Double rawScore;
    private Double penaltyApplied = 0.0;
    private Double finalScore;
    @Column(columnDefinition = "TEXT") private String feedback;
}
