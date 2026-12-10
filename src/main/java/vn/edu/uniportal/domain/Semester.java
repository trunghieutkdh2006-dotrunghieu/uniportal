package vn.edu.uniportal.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Học kỳ, kèm cấu hình đợt đăng ký học phần. Chỉ một học kỳ được đánh dấu active. */
@Entity
@Table(name = "semesters")
@Getter
@Setter
@NoArgsConstructor
public class Semester {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 20)
    private String academicYear;

    @Column(nullable = false)
    private LocalDate regStart;

    @Column(nullable = false)
    private LocalDate regEnd;

    @Column(nullable = false)
    private int minCredits = 14;

    @Column(nullable = false)
    private int maxCredits = 24;

    @Column(nullable = false)
    private boolean active;
}
