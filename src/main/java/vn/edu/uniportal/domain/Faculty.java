package vn.edu.uniportal.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "faculties")
@Getter
@Setter
@NoArgsConstructor
public class Faculty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;
    @Column(length = 120)
    private String deanName;

    @Column(length = 120)
    private String email;

    @Column(length = 120)
    private String office;

    @Column(length = 500)
    private String description;

}
