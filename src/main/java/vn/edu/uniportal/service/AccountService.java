package vn.edu.uniportal.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import vn.edu.uniportal.domain.User;
import vn.edu.uniportal.repo.UserRepository;

@Service
public class AccountService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AccountService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    public void changePassword(User u, String current, String next, String confirm) {
        if (current == null || !encoder.matches(current, u.getPassword())) {
            throw new BusinessException("Mật khẩu hiện tại không đúng.");
        }
        validateNewPassword(next, confirm);
        u.setPassword(encoder.encode(next));
        users.save(u);
    }

    public void updateContact(User u, String email, String phone) {
        String mail = blankToNull(email);
        if (mail != null && !mail.equalsIgnoreCase(u.getEmail())
                && users.existsByEmail(mail)) {
            throw new BusinessException("Email này đã được sử dụng bởi tài khoản khác.");
        }
        u.setEmail(mail);
        u.setPhone(blankToNull(phone));
        users.save(u);
    }

    public void validateNewPassword(String next, String confirm) {
        if (next == null || next.length() < 6) {
            throw new BusinessException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }
        if (!next.equals(confirm)) {
            throw new BusinessException("Xác nhận mật khẩu không khớp.");
        }
    }

    public String encode(String raw) {
        return encoder.encode(raw);
    }

    public static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
