package vn.edu.uniportal.domain;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity @Table(name = "assignments") @Getter @Setter @NoArgsConstructor
public class Assignment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "section_id", nullable = false) private CourseSection section;
    @Column(nullable = false, length = 200) private String title;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(nullable = false) private double maxScore = 10.0;
    @Column(nullable = false) private double weight = 1.0;
    @Column(nullable = false) private LocalDateTime dueDate;
    @Column(nullable = false) private int gracePeriodMinutes = 15;
    private LocalDateTime cutoffDate;
    @Column(nullable = false, length = 10) private String penaltyUnit = "DAY";
    @Column(nullable = false) private double penaltyPercentPerUnit = 10.0;
    @Column(nullable = false) private double maxPenaltyPercent = 50.0;
    @Column(nullable = false) private int maxAttempts = 3;
    @Column(nullable = false, length = 20) private String attemptSelectionRule = "HIGHEST";
}
