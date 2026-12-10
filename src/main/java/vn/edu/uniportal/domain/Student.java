package vn.edu.uniportal.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(length = 120)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(length = 20)
    private String cohort;

    @ManyToOne
    private Major major;

    /** Tài khoản đăng nhập (có thể chưa được cấp, sinh viên tự đăng ký sau). */
    @OneToOne
    @JoinColumn(name = "user_id", unique = true)
    private User user;
}
