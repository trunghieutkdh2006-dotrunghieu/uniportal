package vn.edu.uniportal.service;

import org.springframework.stereotype.Service;
import vn.edu.uniportal.domain.Lecturer;
import vn.edu.uniportal.domain.Student;
import vn.edu.uniportal.domain.User;
import vn.edu.uniportal.repo.LecturerRepository;
import vn.edu.uniportal.repo.StudentRepository;
import vn.edu.uniportal.repo.UserRepository;

import java.security.Principal;

@Service
public class CurrentUserService {

    private final UserRepository users;
    private final StudentRepository students;
    private final LecturerRepository lecturers;

    public CurrentUserService(UserRepository users, StudentRepository students, LecturerRepository lecturers) {
        this.users = users;
        this.students = students;
        this.lecturers = lecturers;
    }

    public User user(Principal principal) {
        return users.findByUsername(principal.getName())
                .orElseThrow(() -> new BusinessException("Tài khoản không tồn tại."));
    }

    public Student student(Principal principal) {
        return students.findByUser(user(principal))
                .orElseThrow(() -> new BusinessException("Tài khoản chưa được liên kết hồ sơ sinh viên."));
    }

    public Lecturer lecturer(Principal principal) {
        return lecturers.findByUser(user(principal))
                .orElseThrow(() -> new BusinessException("Tài khoản chưa được liên kết hồ sơ giảng viên."));
    }
}
