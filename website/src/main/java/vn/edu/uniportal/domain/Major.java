package vn.edu.uniportal.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "majors")
@Getter
@Setter
@NoArgsConstructor
public class Major {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @ManyToOne(optional = false)
    private Faculty faculty;
    private Integer totalCredits;

    @Column(length = 60)
    private String duration;

    @Column(length = 120)
    private String degreeTitle;

    @Column(length = 500)
    private String description;

}
