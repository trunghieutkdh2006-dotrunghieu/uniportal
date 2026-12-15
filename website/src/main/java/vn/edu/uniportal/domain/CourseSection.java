package vn.edu.uniportal.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Lớp học phần: một học phần được mở trong một học kỳ, có giảng viên, sĩ số và lịch học. */
@Entity
@Table(name = "course_sections")
@Getter
@Setter
@NoArgsConstructor
public class CourseSection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @ManyToOne(optional = false)
    private Subject subject;

    @ManyToOne(optional = false)
    private Semester semester;

    @ManyToOne
    private Lecturer lecturer;

    @Column(nullable = false)
    private int capacity = 60;

    /** 2 = Thứ 2 ... 7 = Thứ 7, 8 = Chủ nhật. */
    @Column(nullable = false)
    private int dayOfWeek = 2;

    @Column(nullable = false)
    private int startPeriod = 1;

    @Column(nullable = false)
    private int endPeriod = 3;

    @Column(length = 40)
    private String room;

    public String getDayLabel() {
        return dayOfWeek == 8 ? "Chủ nhật" : "Thứ " + dayOfWeek;
    }

    public String getPeriodLabel() {
        return "Tiết " + startPeriod + "-" + endPeriod;
    }
}
