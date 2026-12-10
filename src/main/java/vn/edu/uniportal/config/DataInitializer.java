package vn.edu.uniportal.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import vn.edu.uniportal.domain.Role;
import vn.edu.uniportal.domain.User;
import vn.edu.uniportal.repo.UserRepository;

/** Chỉ tạo tài khoản quản trị ban đầu (nếu chưa có). Mọi dữ liệu khác được nhập qua giao diện quản trị. */
@Component
public class DataInitializer implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String adminUsername;
    private final String adminPassword;

    public DataInitializer(UserRepository users,
                           PasswordEncoder encoder,
                           @Value("${app.admin.username}") String adminUsername,
                           @Value("${app.admin.password}") String adminPassword) {
        this.users = users;
        this.encoder = encoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!users.existsByUsername(adminUsername)) {
            User admin = new User();
            admin.setUsername(adminUsername);
            admin.setPassword(encoder.encode(adminPassword));
            admin.setFullName("Quản trị viên hệ thống");
            admin.setRole(Role.ADMIN);
            admin.setEnabled(true);
            users.save(admin);
        }
    }
}
