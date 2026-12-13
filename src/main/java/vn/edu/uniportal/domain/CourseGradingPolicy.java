package vn.edu.uniportal.domain;
import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "course_grading_policies") @Getter @Setter @NoArgsConstructor
public class CourseGradingPolicy {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @OneToOne(optional = false) @JoinColumn(name = "section_id", unique = true, nullable = false) private CourseSection section;
    @Column(nullable = false) private int processWeight = 40;
    @Column(nullable = false) private int finalWeight = 60;
    @Column(nullable = false, length = 20) private String roundingRule = "ONE_DECIMAL";
    @Column(nullable = false) private double passThreshold = 4.0;
    @Column(nullable = false) private double minFinalScore = 3.0;
}
