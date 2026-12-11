package vn.edu.uniportal.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Order(10)
public class JsonDataLoader implements CommandLineRunner {

    @PersistenceContext
    private EntityManager em;

    private final PasswordEncoder passwordEncoder;

    public JsonDataLoader(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
                String encoded123456 = passwordEncoder.encode("123456");
        em.createNativeQuery("UPDATE users SET password = :pw, enabled = true WHERE username = 'admin'")
          .setParameter("pw", encoded123456)
          .executeUpdate();
        ClassPathResource res = new ClassPathResource("seed-data.json");
        if (!res.exists()) return;
        Long existing = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM users").getSingleResult()).longValue();
        if (existing > 1) return;

        String encoded123456 = passwordEncoder.encode("123456");
        ObjectMapper mapper = new ObjectMapper();
        try (InputStream is = res.getInputStream()) {
            Map<String, List<Map<String, Object>>> data = mapper.readValue(is, new TypeReference<>() {});
            String[] order = {"faculties", "majors", "semesters", "users", "lecturers", "students", "subjects", "course_sections", "enrollments"};

            em.createNativeQuery("SET REFERENTIAL_INTEGRITY FALSE").executeUpdate();
            for (String tbl : order) {
                List<Map<String, Object>> rows = data.get(tbl);
                if (rows == null || rows.isEmpty()) continue;
                em.createNativeQuery("DELETE FROM " + tbl).executeUpdate();

                for (Map<String, Object> row : rows) {
                    if ("users".equals(tbl)) {
                        row.put("password", encoded123456);
                        row.put("enabled", true);
                    }
                    List<String> cols = row.keySet().stream().collect(Collectors.toList());
                    String colNames = String.join(", ", cols);
                    String params = cols.stream().map(c -> ":" + c).collect(Collectors.joining(", "));
                    var query = em.createNativeQuery("INSERT INTO " + tbl + " (" + colNames + ") VALUES (" + params + ")");
                    for (String c : cols) {
                        Object val = row.get(c);
                        if (("enabled".equals(c) || "active".equals(c)) && val instanceof Number) {
                            val = ((Number) val).intValue() == 1;
                        }
                        query.setParameter(c, val);
                    }
                    query.executeUpdate();
                }
            }
            em.createNativeQuery("SET REFERENTIAL_INTEGRITY TRUE").executeUpdate();
        }
        // Đảm bảo tài khoản admin luôn tồn tại với mật khẩu 123456
        em.createNativeQuery("UPDATE users SET password = :pw, enabled = true")
          .setParameter("pw", encoded123456)
          .executeUpdate();
    }
}
