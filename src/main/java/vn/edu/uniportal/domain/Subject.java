package vn.edu.uniportal.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Học phần (môn học). */
@Entity
@Table(name = "subjects")
@Getter
@Setter
@NoArgsConstructor
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false)
    private int credits;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubjectType type = SubjectType.REQUIRED;

    @ManyToOne(optional = false)
    private Faculty faculty;

    /** Học phần tiên quyết (nullable). */
    @ManyToOne
    private Subject prerequisite;
    private Integer theoryHours;

    private Integer practiceHours;

    @Column(length = 60)
    private String weightRatio;

    @Column(length = 500)
    private String syllabus;

}
