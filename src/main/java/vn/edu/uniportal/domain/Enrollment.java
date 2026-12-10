package vn.edu.uniportal.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Đăng ký học phần của sinh viên vào một lớp học phần (kèm điểm thành phần). */
@Entity
@Table(name = "enrollments",
       uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "section_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Student student;

    @ManyToOne(optional = false)
    private CourseSection section;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EnrollmentStatus status = EnrollmentStatus.REGISTERED;

    @Column(nullable = false)
    private LocalDateTime registeredAt = LocalDateTime.now();

    /** Điểm giữa kỳ (thang 10). */
    private Double midterm;

    /** Điểm cuối kỳ (thang 10). */
    private Double finalScore;

    /** Điểm tổng kết = 40% giữa kỳ + 60% cuối kỳ. */
    public Double getTotal() {
        if (midterm == null || finalScore == null) return null;
        return Math.round((midterm * 0.4 + finalScore * 0.6) * 10) / 10.0;
    }

    public String getLetter() {
        Double t = getTotal();
        if (t == null) return "—";
        if (t >= 8.5) return "A";
        if (t >= 7.0) return "B";
        if (t >= 5.5) return "C";
        if (t >= 4.0) return "D";
        return "F";
    }

    public boolean isPassed() {
        Double t = getTotal();
        return t != null && t >= 4.0;
    }
}
