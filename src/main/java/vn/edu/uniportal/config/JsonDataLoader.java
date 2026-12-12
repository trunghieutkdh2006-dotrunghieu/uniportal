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
        if (existing > 1) {
            try {
                em.createNativeQuery("UPDATE enrollments SET midterm = NULL, final_score = NULL WHERE section_id IN (SELECT id FROM course_sections WHERE semester_id = 1)").executeUpdate();
                Long pastGrades = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM enrollments e JOIN course_sections cs ON e.section_id = cs.id WHERE e.student_id = 1 AND cs.semester_id = 2 AND e.final_score IS NOT NULL").getSingleResult()).longValue();
                if (pastGrades == 0) {
                    em.createNativeQuery("INSERT INTO course_sections (id, code, room, day_of_week, start_period, end_period, capacity, semester_id, subject_id, lecturer_id) SELECT 901, 'MAT1001-HK2', 'A2-301', 2, 1, 3, 50, 2, 1, 1 WHERE NOT EXISTS (SELECT 1 FROM course_sections WHERE id = 901)").executeUpdate();
                    em.createNativeQuery("INSERT INTO course_sections (id, code, room, day_of_week, start_period, end_period, capacity, semester_id, subject_id, lecturer_id) SELECT 902, 'MAT1002-HK2', 'A2-302', 3, 1, 3, 50, 2, 2, 1 WHERE NOT EXISTS (SELECT 1 FROM course_sections WHERE id = 902)").executeUpdate();
                    em.createNativeQuery("INSERT INTO course_sections (id, code, room, day_of_week, start_period, end_period, capacity, semester_id, subject_id, lecturer_id) SELECT 903, 'PHY1001-HK2', 'A2-303', 4, 1, 3, 50, 2, 3, 1 WHERE NOT EXISTS (SELECT 1 FROM course_sections WHERE id = 903)").executeUpdate();
                    em.createNativeQuery("INSERT INTO course_sections (id, code, room, day_of_week, start_period, end_period, capacity, semester_id, subject_id, lecturer_id) SELECT 904, 'INT1000-HK2', 'A2-304', 5, 1, 3, 50, 2, 4, 1 WHERE NOT EXISTS (SELECT 1 FROM course_sections WHERE id = 904)").executeUpdate();
                    em.createNativeQuery("INSERT INTO enrollments (id, registered_at, status, midterm, final_score, student_id, section_id) SELECT 901, '2026-01-15 09:30:00', 'REGISTERED', 8.5, 9.0, 1, 901 WHERE NOT EXISTS (SELECT 1 FROM enrollments WHERE id = 901)").executeUpdate();
                    em.createNativeQuery("INSERT INTO enrollments (id, registered_at, status, midterm, final_score, student_id, section_id) SELECT 902, '2026-01-15 09:31:00', 'REGISTERED', 8.0, 8.5, 1, 902 WHERE NOT EXISTS (SELECT 1 FROM enrollments WHERE id = 902)").executeUpdate();
                    em.createNativeQuery("INSERT INTO enrollments (id, registered_at, status, midterm, final_score, student_id, section_id) SELECT 903, '2026-01-15 09:32:00', 'REGISTERED', 9.0, 9.5, 1, 903 WHERE NOT EXISTS (SELECT 1 FROM enrollments WHERE id = 903)").executeUpdate();
                    em.createNativeQuery("INSERT INTO enrollments (id, registered_at, status, midterm, final_score, student_id, section_id) SELECT 904, '2026-01-15 09:33:00', 'REGISTERED', 7.5, 8.5, 1, 904 WHERE NOT EXISTS (SELECT 1 FROM enrollments WHERE id = 904)").executeUpdate();
                }
                em.createNativeQuery("UPDATE course_sections SET code = 'INT1003-HK2', subject_id = 3 WHERE id = 901").executeUpdate();
                em.createNativeQuery("UPDATE course_sections SET code = 'INT1004-HK2', subject_id = 4 WHERE id = 902").executeUpdate();
                em.createNativeQuery("UPDATE course_sections SET code = 'INT1005-HK2', subject_id = 5 WHERE id = 903").executeUpdate();
                em.createNativeQuery("UPDATE course_sections SET code = 'INT1006-HK2', subject_id = 6 WHERE id = 904").executeUpdate();
                            em.createNativeQuery("UPDATE course_sections SET code = 'MAT1001-HK2', subject_id = (SELECT id FROM subjects WHERE id NOT IN (SELECT subject_id FROM course_sections WHERE id IN (SELECT section_id FROM enrollments WHERE student_id = 1 AND semester_id = 1)) ORDER BY id LIMIT 1 OFFSET 0) WHERE id = 901").executeUpdate();
                em.createNativeQuery("UPDATE course_sections SET code = 'MAT1002-HK2', subject_id = (SELECT id FROM subjects WHERE id NOT IN (SELECT subject_id FROM course_sections WHERE id IN (SELECT section_id FROM enrollments WHERE student_id = 1 AND semester_id = 1)) ORDER BY id LIMIT 1 OFFSET 1) WHERE id = 902").executeUpdate();
                em.createNativeQuery("UPDATE course_sections SET code = 'PHY1001-HK2', subject_id = (SELECT id FROM subjects WHERE id NOT IN (SELECT subject_id FROM course_sections WHERE id IN (SELECT section_id FROM enrollments WHERE student_id = 1 AND semester_id = 1)) ORDER BY id LIMIT 1 OFFSET 2) WHERE id = 903").executeUpdate();
                em.createNativeQuery("UPDATE course_sections SET code = 'INT1000-HK2', subject_id = (SELECT id FROM subjects WHERE id NOT IN (SELECT subject_id FROM course_sections WHERE id IN (SELECT section_id FROM enrollments WHERE student_id = 1 AND semester_id = 1)) ORDER BY id LIMIT 1 OFFSET 3) WHERE id = 904").executeUpdate();
                            em.createNativeQuery("UPDATE course_sections SET subject_id = (SELECT MIN(id) FROM subjects WHERE code NOT IN ('INT1001','INT1002','INT1003','INT1004','INT1005','INT1006','INT1007','DTV1001')), code = CONCAT((SELECT code FROM subjects WHERE id = (SELECT MIN(id) FROM subjects WHERE code NOT IN ('INT1001','INT1002','INT1003','INT1004','INT1005','INT1006','INT1007','DTV1001'))), '-HK2') WHERE id = 903").executeUpdate();
            } catch (Exception ignored) {}
            return;
        }

        encoded123456 = passwordEncoder.encode("123456");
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
