package vn.edu.uniportal.web.admin;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uniportal.domain.*;
import vn.edu.uniportal.repo.*;
import vn.edu.uniportal.service.AccountService;
import vn.edu.uniportal.service.BusinessException;
import vn.edu.uniportal.web.ui.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static vn.edu.uniportal.web.ui.Fields.*;

/**
 * Các định nghĩa CRUD cho từng nhóm dữ liệu quản trị. Mỗi lớp là một bean dùng
 * chung khung
 * danh sách / form / chi tiết (AdminCrudController).
 */
public final class AdminEntities {

    private AdminEntities() {
    }

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // ---- Tiện ích đọc tham số form ----

    static String req(Map<String, String> p, String name, String label) {
        String v = trimOrNull(p.get(name));
        if (v == null)
            throw new BusinessException("Vui lòng nhập " + label + ".");
        return v;
    }

    static String opt(Map<String, String> p, String name) {
        return trimOrNull(p.get(name));
    }

    static int intOf(Map<String, String> p, String name, String label) {
        try {
            return Integer.parseInt(req(p, name, label));
        } catch (NumberFormatException e) {
            throw new BusinessException(label + " phải là số nguyên.");
        }
    }

    static Long longOpt(Map<String, String> p, String name) {
        String v = opt(p, name);
        if (v == null)
            return null;
        try {
            return Long.valueOf(v);
        } catch (NumberFormatException e) {
            throw new BusinessException("Giá trị không hợp lệ cho " + name + ".");
        }
    }

    static LocalDate dateOf(Map<String, String> p, String name, String label) {
        try {
            return LocalDate.parse(req(p, name, label));
        } catch (java.time.format.DateTimeParseException e) {
            throw new BusinessException(label + " không đúng định dạng ngày.");
        }
    }

    static List<Opt> optsOf(Collection<?> items, java.util.function.Function<Object, Opt> f) {
        List<Opt> out = new ArrayList<>();
        for (Object o : items)
            out.add(f.apply(o));
        return out;
    }

    static String dt(LocalDateTime t) {
        return t == null ? "—" : t.format(DT);
    }

    static String yesNo(boolean b) {
        return b ? "Có" : "Không";
    }

    static <T> T find(Optional<T> o, String msg) {
        return o.orElseThrow(() -> new BusinessException(msg));
    }

    // =====================================================================
    // Sinh viên
    // =====================================================================
    @Component
    public static class StudentAdmin implements EntityAdmin {
        private final StudentRepository students;
        private final MajorRepository majors;
        private final UserRepository users;
        private final EnrollmentRepository enrollments;
        private final SemesterRepository semesters;
        private final AccountService accounts;

        public StudentAdmin(StudentRepository students, MajorRepository majors, UserRepository users,
                EnrollmentRepository enrollments, SemesterRepository semesters, AccountService accounts) {
            this.students = students;
            this.majors = majors;
            this.users = users;
            this.enrollments = enrollments;
            this.semesters = semesters;
            this.accounts = accounts;
        }

        public String key() {
            return "students";
        }

        public String title() {
            return "Quản lý sinh viên";
        }

        public String itemName() {
            return "sinh viên";
        }

        public List<String> headers() {
            return List.of("Mã SV", "Họ và tên", "Ngành", "Khóa", "Tài khoản");
        }

        public List<Row> rows(String q, String filter) {
            List<Row> out = new ArrayList<>();
            for (Student s : students.findAllByOrderByCodeAsc()) {
                if (!matches(q, s.getCode(), s.getFullName()))
                    continue;
                out.add(new Row(s.getId(), Arrays.asList(s.getCode(), s.getFullName(),
                        s.getMajor() == null ? "—" : s.getMajor().getName(),
                        nz(s.getCohort()), s.getUser() == null ? "Chưa cấp" : "Đã cấp")));
            }
            return out;
        }

        public List<Field> fields(Long id, Map<String, String> v) {
            Student s = id == null ? new Student() : find(students.findById(id), "Sinh viên không tồn tại.");
            Field code = text("code", "Mã sinh viên", val(v, "code", s.getCode()), true);
            code.setReadonly(id != null);
            List<Opt> majorOpts = new ArrayList<>();
            for (Major m : majors.findAllByOrderByNameAsc())
                majorOpts.add(new Opt(m.getId().toString(), m.getName()));
            return List.of(
                    code,
                    text("fullName", "Họ và tên", val(v, "fullName", s.getFullName()), true),
                    email("email", "Email", val(v, "email", s.getEmail())),
                    text("phone", "Số điện thoại", val(v, "phone", s.getPhone()), false),
                    text("cohort", "Khóa", val(v, "cohort", s.getCohort()), false),
                    select("majorId", "Ngành", val(v, "majorId", s.getMajor() == null ? null : s.getMajor().getId()),
                            false, blankOption(majorOpts, "-- Chọn ngành --")),
                    password("password", "Mật khẩu tài khoản (để trống nếu không cấp/đổi)", false));
        }

        @Transactional
        public void save(Long id, Map<String, String> p) {
            String name = req(p, "fullName", "họ và tên");
            String email = opt(p, "email");
            Student s;
            if (id == null) {
                String code = req(p, "code", "mã sinh viên");
                if (students.existsByCode(code))
                    throw new BusinessException("Mã sinh viên đã tồn tại.");
                s = new Student();
                s.setCode(code);
            } else {
                s = find(students.findById(id), "Sinh viên không tồn tại.");
            }
            s.setFullName(name);
            s.setEmail(email);
            s.setPhone(opt(p, "phone"));
            s.setCohort(opt(p, "cohort"));
            Long mid = longOpt(p, "majorId");
            s.setMajor(mid == null ? null : majors.findById(mid).orElse(null));

            String pwd = opt(p, "password");
            if (pwd != null) {
                accounts.validateNewPassword(pwd, pwd);
                User u = s.getUser();
                if (u == null) {
                    if (users.existsByUsername(s.getCode())) {
                        throw new BusinessException("Tên đăng nhập " + s.getCode() + " đã tồn tại.");
                    }
                    u = new User();
                    u.setUsername(s.getCode());
                    u.setRole(Role.STUDENT);
                }
                u.setFullName(name);
                u.setPassword(accounts.encode(pwd));
                s.setUser(users.save(u));
            } else if (s.getUser() != null) {
                s.getUser().setFullName(name);
                users.save(s.getUser());
            }
            students.save(s);
        }

        @Transactional
        public void delete(Long id) {
            Student s = find(students.findById(id), "Sinh viên không tồn tại.");
            enrollments.deleteAll(enrollments.findHistory(s));
            User u = s.getUser();
            students.delete(s);
            students.flush();
            if (u != null)
                users.delete(u);
        }

        public Detail detail(Long id) {
            Student s = find(students.findById(id), "Sinh viên không tồn tại.");
            Detail d = new Detail();
            d.setTitle(s.getFullName());
            d.getItems().add(new KV("Mã sinh viên", s.getCode()));
            d.getItems().add(new KV("Họ và tên", s.getFullName()));
            d.getItems().add(new KV("Email", nz(s.getEmail())));
            d.getItems().add(new KV("Số điện thoại", nz(s.getPhone())));
            d.getItems().add(new KV("Ngành", s.getMajor() == null ? "—" : s.getMajor().getName()));
            d.getItems().add(new KV("Khóa", nz(s.getCohort())));
            d.getItems()
                    .add(new KV("Tài khoản đăng nhập", s.getUser() == null ? "Chưa cấp" : s.getUser().getUsername()));
            d.setRelatedTitle("Lịch sử đăng ký học phần");
            d.setRelatedHeaders(List.of("Mã lớp", "Học phần", "Trạng thái", "Điểm tổng kết"));
            d.setRelatedBase("/admin/sections");
            for (Enrollment e : enrollments.findHistory(s)) {
                d.getRelated().add(new Row(e.getSection().getId(), Arrays.asList(e.getSection().getCode(),
                        e.getSection().getSubject().getName(), e.getStatus().getLabel(),
                        e.getTotal() == null ? "—" : e.getTotal().toString())));
            }
            return d;
        }
    }

    // =====================================================================
    // Giảng viên
    // =====================================================================
    @Component
    public static class LecturerAdmin implements EntityAdmin {
        private final LecturerRepository lecturers;
        private final FacultyRepository faculties;
        private final UserRepository users;
        private final CourseSectionRepository sections;
        private final AccountService accounts;

        public LecturerAdmin(LecturerRepository lecturers, FacultyRepository faculties, UserRepository users,
                CourseSectionRepository sections, AccountService accounts) {
            this.lecturers = lecturers;
            this.faculties = faculties;
            this.users = users;
            this.sections = sections;
            this.accounts = accounts;
        }

        public String key() {
            return "lecturers";
        }

        public String title() {
            return "Quản lý giảng viên";
        }

        public String itemName() {
            return "giảng viên";
        }

        public List<String> headers() {
            return List.of("Mã GV", "Họ và tên", "Học hàm / Học vị", "Khoa", "Tài khoản");
        }

        public List<Row> rows(String q, String filter) {
            List<Row> out = new ArrayList<>();
            for (Lecturer l : lecturers.findAllByOrderByCodeAsc()) {
                if (!matches(q, l.getCode(), l.getFullName()))
                    continue;
                out.add(new Row(l.getId(), Arrays.asList(l.getCode(), l.getFullName(), nz(l.getTitle()),
                        l.getFaculty() == null ? "—" : l.getFaculty().getName(),
                        l.getUser() == null ? "Chưa cấp" : "Đã cấp")));
            }
            return out;
        }

        public List<Field> fields(Long id, Map<String, String> v) {
            Lecturer l = id == null ? new Lecturer() : find(lecturers.findById(id), "Giảng viên không tồn tại.");
            Field code = text("code", "Mã giảng viên", val(v, "code", l.getCode()), true);
            code.setReadonly(id != null);
            List<Opt> facOpts = new ArrayList<>();
            for (Faculty f : faculties.findAllByOrderByNameAsc())
                facOpts.add(new Opt(f.getId().toString(), f.getName()));
            return List.of(
                    code,
                    text("fullName", "Họ và tên", val(v, "fullName", l.getFullName()), true),
                    text("title", "Học hàm / Học vị", val(v, "title", l.getTitle()), false),
                    email("email", "Email", val(v, "email", l.getEmail())),
                    text("phone", "Số điện thoại", val(v, "phone", l.getPhone()), false),
                    select("facultyId", "Khoa",
                            val(v, "facultyId", l.getFaculty() == null ? null : l.getFaculty().getId()),
                            false, blankOption(facOpts, "-- Chọn khoa --")),
                    password("password", "Mật khẩu tài khoản (để trống nếu không cấp/đổi)", false));
        }

        @Transactional
        public void save(Long id, Map<String, String> p) {
            String name = req(p, "fullName", "họ và tên");
            Lecturer l;
            if (id == null) {
                String code = req(p, "code", "mã giảng viên");
                if (lecturers.existsByCode(code))
                    throw new BusinessException("Mã giảng viên đã tồn tại.");
                l = new Lecturer();
                l.setCode(code);
            } else {
                l = find(lecturers.findById(id), "Giảng viên không tồn tại.");
            }
            l.setFullName(name);
            l.setTitle(opt(p, "title"));
            l.setEmail(opt(p, "email"));
            l.setPhone(opt(p, "phone"));
            Long fid = longOpt(p, "facultyId");
            l.setFaculty(fid == null ? null : faculties.findById(fid).orElse(null));

            String pwd = opt(p, "password");
            if (pwd != null) {
                accounts.validateNewPassword(pwd, pwd);
                User u = l.getUser();
                if (u == null) {
                    if (users.existsByUsername(l.getCode())) {
                        throw new BusinessException("Tên đăng nhập " + l.getCode() + " đã tồn tại.");
                    }
                    u = new User();
                    u.setUsername(l.getCode());
                    u.setRole(Role.LECTURER);
                }
                u.setFullName(name);
                u.setPassword(accounts.encode(pwd));
                l.setUser(users.save(u));
            } else if (l.getUser() != null) {
                l.getUser().setFullName(name);
                users.save(l.getUser());
            }
            lecturers.save(l);
        }

        @Transactional
        public void delete(Long id) {
            Lecturer l = find(lecturers.findById(id), "Giảng viên không tồn tại.");
            for (CourseSection cs : sections.findAll()) {
                if (cs.getLecturer() != null && cs.getLecturer().getId().equals(l.getId())) {
                    cs.setLecturer(null);
                    sections.save(cs);
                }
            }
            User u = l.getUser();
            lecturers.delete(l);
            lecturers.flush();
            if (u != null)
                users.delete(u);
        }

        public Detail detail(Long id) {
            Lecturer l = find(lecturers.findById(id), "Giảng viên không tồn tại.");
            Detail d = new Detail();
            d.setTitle(l.getFullName());
            d.getItems().add(new KV("Mã giảng viên", l.getCode()));
            d.getItems().add(new KV("Họ và tên", l.getFullName()));
            d.getItems().add(new KV("Học hàm / Học vị", nz(l.getTitle())));
            d.getItems().add(new KV("Email", nz(l.getEmail())));
            d.getItems().add(new KV("Số điện thoại", nz(l.getPhone())));
            d.getItems().add(new KV("Khoa", l.getFaculty() == null ? "—" : l.getFaculty().getName()));
            d.getItems()
                    .add(new KV("Tài khoản đăng nhập", l.getUser() == null ? "Chưa cấp" : l.getUser().getUsername()));
            d.setRelatedTitle("Lớp học phần phụ trách");
            d.setRelatedHeaders(List.of("Mã lớp", "Học phần", "Học kỳ", "Lịch học"));
            d.setRelatedBase("/admin/sections");
            for (CourseSection cs : sections.findAll()) {
                if (cs.getLecturer() != null && cs.getLecturer().getId().equals(l.getId())) {
                    d.getRelated().add(new Row(cs.getId(), Arrays.asList(cs.getCode(), cs.getSubject().getName(),
                            cs.getSemester().getCode(), cs.getDayLabel() + ", " + cs.getPeriodLabel())));
                }
            }
            return d;
        }
    }

    // =====================================================================
    // Khoa
    // =====================================================================
    @Component
    public static class FacultyAdmin implements EntityAdmin {
        private final FacultyRepository faculties;
        private final MajorRepository majors;

        public FacultyAdmin(FacultyRepository faculties, MajorRepository majors) {
            this.faculties = faculties;
            this.majors = majors;
        }

        public String key() {
            return "faculties";
        }

        public String title() {
            return "Quản lý khoa";
        }

        public String itemName() {
            return "khoa";
        }

        public List<String> headers() {
            return List.of("Mã khoa", "Tên khoa", "Trưởng khoa", "Email", "Văn phòng");
        }

        public List<Row> rows(String q, String filter) {
            List<Row> out = new ArrayList<>();
            for (Faculty f : faculties.findAllByOrderByNameAsc()) {
                if (matches(q, f.getCode(), f.getName(), f.getDeanName(), f.getEmail(), f.getOffice())) {
                    out.add(new Row(f.getId(), Arrays.asList(
                            f.getCode(),
                            f.getName(),
                            f.getDeanName() == null ? "—" : f.getDeanName(),
                            f.getEmail() == null ? "—" : f.getEmail(),
                            f.getOffice() == null ? "—" : f.getOffice())));
                }
            }
            return out;
        }

        public List<Field> fields(Long id, Map<String, String> v) {
            Faculty f = id == null ? new Faculty() : find(faculties.findById(id), "Khoa không tồn tại.");
            return List.of(
                    text("code", "Mã khoa", val(v, "code", f.getCode()), true),
                    text("name", "Tên khoa", val(v, "name", f.getName()), true),
                    text("deanName", "Trưởng khoa", val(v, "deanName", f.getDeanName()), false),
                    email("email", "Email văn phòng khoa", val(v, "email", f.getEmail())),
                    text("office", "Văn phòng / Số điện thoại", val(v, "office", f.getOffice()), false),
                    textarea("description", "Giới thiệu / Chức năng khoa", val(v, "description", f.getDescription()),
                            false));
        }

        public void save(Long id, Map<String, String> p) {
            String code = req(p, "code", "mã khoa");
            String name = req(p, "name", "tên khoa");
            Faculty f = id == null ? new Faculty() : find(faculties.findById(id), "Khoa không tồn tại.");
            f.setCode(code);
            f.setName(name);
            f.setDeanName(trimOrNull(p.get("deanName")));
            f.setEmail(trimOrNull(p.get("email")));
            f.setOffice(trimOrNull(p.get("office")));
            f.setDescription(trimOrNull(p.get("description")));
            f.setDeanName(Fields.trimOrNull(p.get("deanName")));
            f.setEmail(Fields.trimOrNull(p.get("email")));
            f.setOffice(Fields.trimOrNull(p.get("office")));
            f.setDescription(Fields.trimOrNull(p.get("description")));
            faculties.save(f);
        }

        public void delete(Long id) {
            faculties.delete(find(faculties.findById(id), "Khoa không tồn tại."));
        }

        public Detail detail(Long id) {
            Faculty f = find(faculties.findById(id), "Khoa không tồn tại.");
            Detail d = new Detail();
            d.setTitle(f.getName());
            d.getItems().add(new KV("Mã khoa", f.getCode()));
            d.getItems().add(new KV("Tên khoa", f.getName()));
            d.getItems().add(new KV("Mô tả", nz(f.getDescription())));
            d.getItems().add(new KV("Văn phòng", nz(f.getOffice())));
            d.setRelatedTitle("Ngành đào tạo");
            d.setRelatedHeaders(List.of("Mã ngành", "Tên ngành"));
            d.setRelatedBase("/admin/majors");
            for (Major m : majors.findAllByOrderByNameAsc()) {
                if (m.getFaculty().getId().equals(f.getId())) {
                    d.getRelated().add(new Row(m.getId(), Arrays.asList(m.getCode(), m.getName())));
                }
            }
            return d;
        }
    }

    // =====================================================================
    // Ngành
    // =====================================================================
    @Component
    public static class MajorAdmin implements EntityAdmin {
        private final MajorRepository majors;
        private final FacultyRepository faculties;

        public MajorAdmin(MajorRepository majors, FacultyRepository faculties) {
            this.majors = majors;
            this.faculties = faculties;
        }

        public String key() {
            return "majors";
        }

        public String title() {
            return "Quản lý ngành";
        }

        public String itemName() {
            return "ngành";
        }

        public List<String> headers() {
            return List.of("Mã ngành", "Tên ngành", "Khoa quản lý", "Tín chỉ", "Thời gian", "Danh hiệu");
        }

        public List<Row> rows(String q, String filter) {
            List<Row> out = new ArrayList<>();
            for (Major m : majors.findAllByOrderByNameAsc()) {
                if (matches(q, m.getCode(), m.getName())) {
                    out.add(new Row(m.getId(),
                            Arrays.asList(m.getCode(), m.getName(), m.getFaculty().getName(),
                                    m.getTotalCredits() == null ? "—" : m.getTotalCredits() + " TC",
                                    m.getDuration() == null ? "—" : m.getDuration(),
                                    m.getDegreeTitle() == null ? "—" : m.getDegreeTitle())));
                }
            }
            return out;
        }

        public List<Field> fields(Long id, Map<String, String> v) {
            Major m = id == null ? new Major() : find(majors.findById(id), "Ngành không tồn tại.");
            List<Opt> facOpts = new ArrayList<>();
            for (Faculty f : faculties.findAllByOrderByNameAsc())
                facOpts.add(new Opt(f.getId().toString(), f.getName()));
            return List.of(text("code", "Mã ngành", val(v, "code", m.getCode()), true),
                    text("name", "Tên ngành", val(v, "name", m.getName()), true),
                    select("facultyId", "Khoa quản lý",
                            val(v, "facultyId", m.getFaculty() == null ? null : m.getFaculty().getId()),
                            true, blankOption(facOpts, "-- Chọn khoa --")),
                    number("totalCredits", "Tổng số tín chỉ đào tạo", val(v, "totalCredits", m.getTotalCredits()),
                            false),
                    text("duration", "Thời gian đào tạo (VD: 4 năm)", val(v, "duration", m.getDuration()), false),
                    text("degreeTitle", "Danh hiệu tốt nghiệp (VD: Kỹ sư, Cử nhân)",
                            val(v, "degreeTitle", m.getDegreeTitle()), false),
                    textarea("description", "Chuẩn đầu ra / Định hướng nghề nghiệp",
                            val(v, "description", m.getDescription()), false));
        }

        public void save(Long id, Map<String, String> p) {
            Major m = id == null ? new Major() : find(majors.findById(id), "Ngành không tồn tại.");
            m.setCode(req(p, "code", "mã ngành"));
            m.setName(req(p, "name", "tên ngành"));
            Long fid = longOpt(p, "facultyId");
            if (fid == null)
                throw new BusinessException("Vui lòng chọn khoa quản lý.");
            m.setFaculty(find(faculties.findById(fid), "Khoa không tồn tại."));
            String tcStr = trimOrNull(p.get("totalCredits"));
            Integer tc = tcStr == null ? null : Integer.parseInt(tcStr);
            if (tc != null && tc <= 0)
                throw new BusinessException("Tổng số tín chỉ đào tạo phải lớn hơn 0.");
            m.setTotalCredits(tc);
            m.setDuration(trimOrNull(p.get("duration")));
            m.setDegreeTitle(trimOrNull(p.get("degreeTitle")));
            m.setDescription(trimOrNull(p.get("description")));
            majors.save(m);
        }

        public void delete(Long id) {
            majors.delete(find(majors.findById(id), "Ngành không tồn tại."));
        }

        public Detail detail(Long id) {
            Major m = find(majors.findById(id), "Ngành không tồn tại.");
            Detail d = new Detail();
            d.setTitle(m.getName());
            d.getItems().add(new KV("Mã ngành", m.getCode()));
            d.getItems().add(new KV("Tên ngành", m.getName()));
            d.getItems().add(new KV("Khoa quản lý", m.getFaculty().getName()));
            return d;
        }
    }

    // =====================================================================
    // Học phần (môn học)
    // =====================================================================
    @Component
    public static class SubjectAdmin implements EntityAdmin {
        private final SubjectRepository subjects;
        private final FacultyRepository faculties;
        private final CourseSectionRepository sections;

        public SubjectAdmin(SubjectRepository subjects, FacultyRepository faculties, CourseSectionRepository sections) {
            this.subjects = subjects;
            this.faculties = faculties;
            this.sections = sections;
        }

        public String key() {
            return "subjects";
        }

        public String title() {
            return "Quản lý môn học";
        }

        public String itemName() {
            return "học phần";
        }

        public List<String> headers() {
            return List.of("Mã HP", "Tên học phần", "Tín chỉ", "Loại", "Tiên quyết");
        }

        public List<Row> rows(String q, String filter) {
            List<Row> out = new ArrayList<>();
            for (Subject s : subjects.findAllByOrderByCodeAsc()) {
                if (matches(q, s.getCode(), s.getName())) {
                    out.add(new Row(s.getId(), Arrays.asList(s.getCode(), s.getName(), String.valueOf(s.getCredits()),
                            s.getType().getLabel(),
                            s.getPrerequisite() == null ? "—" : s.getPrerequisite().getCode())));
                }
            }
            return out;
        }

        public List<Field> fields(Long id, Map<String, String> v) {
            Subject s = id == null ? new Subject() : find(subjects.findById(id), "Học phần không tồn tại.");
            List<Opt> facOpts = new ArrayList<>();
            for (Faculty f : faculties.findAllByOrderByNameAsc())
                facOpts.add(new Opt(f.getId().toString(), f.getName()));
            List<Opt> preOpts = new ArrayList<>();
            for (Subject o : subjects.findAllByOrderByCodeAsc()) {
                if (id == null || !o.getId().equals(id))
                    preOpts.add(new Opt(o.getId().toString(), o.getCode() + " - " + o.getName()));
            }
            List<Opt> typeOpts = new ArrayList<>();
            for (SubjectType t : SubjectType.values())
                typeOpts.add(new Opt(t.name(), t.getLabel()));
            Field code = text("code", "Mã học phần", val(v, "code", s.getCode()), true);
            code.setReadonly(id != null);
            return List.of(code,
                    text("name", "Tên học phần", val(v, "name", s.getName()), true),
                    number("credits", "Số tín chỉ", val(v, "credits", id == null ? "3" : s.getCredits()), true),
                    select("type", "Loại học phần", val(v, "type", s.getType().name()), true, typeOpts),
                    select("facultyId", "Khoa",
                            val(v, "facultyId", s.getFaculty() == null ? null : s.getFaculty().getId()),
                            true, blankOption(facOpts, "-- Chọn khoa --")),
                    select("prerequisiteId", "Học phần tiên quyết",
                            val(v, "prerequisiteId", s.getPrerequisite() == null ? null : s.getPrerequisite().getId()),
                            false, blankOption(preOpts, "-- Không có --")),
                    number("theoryHours", "Số tiết lý thuyết", val(v, "theoryHours", s.getTheoryHours()), false),
                    number("practiceHours", "Số tiết thực hành / thí nghiệm",
                            val(v, "practiceHours", s.getPracticeHours()), false),
                    text("weightRatio", "Tỷ lệ điểm (VD: 40% GK - 60% CK)", val(v, "weightRatio", s.getWeightRatio()),
                            false),
                    textarea("syllabus", "Đề cương tóm tắt / Mục tiêu học phần", val(v, "syllabus", s.getSyllabus()),
                            false));
        }

        public void save(Long id, Map<String, String> p) {
            Subject s;
            if (id == null) {
                String code = req(p, "code", "mã học phần");
                if (subjects.findAllByOrderByCodeAsc().stream().anyMatch(x -> x.getCode().equalsIgnoreCase(code))) {
                    throw new BusinessException("Mã học phần đã tồn tại.");
                }
                s = new Subject();
                s.setCode(code);
            } else {
                s = find(subjects.findById(id), "Học phần không tồn tại.");
            }
            s.setName(req(p, "name", "tên học phần"));
            int credits = intOf(p, "credits", "Số tín chỉ");
            if (credits < 1 || credits > 10)
                throw new BusinessException("Số tín chỉ phải từ 1 đến 10.");
            s.setCredits(credits);
            s.setType(SubjectType.valueOf(req(p, "type", "loại học phần")));
            Long fid = longOpt(p, "facultyId");
            if (fid == null)
                throw new BusinessException("Vui lòng chọn khoa.");
            s.setFaculty(find(faculties.findById(fid), "Khoa không tồn tại."));
            Long pid = longOpt(p, "prerequisiteId");
            if (pid != null && s.getId() != null && pid.equals(s.getId())) {
                throw new BusinessException("Học phần không thể là tiên quyết của chính nó.");
            }
            s.setPrerequisite(pid == null ? null : find(subjects.findById(pid), "Học phần tiên quyết không tồn tại."));
            subjects.save(s);
        }

        public void delete(Long id) {
            subjects.delete(find(subjects.findById(id), "Học phần không tồn tại."));
        }

        public Detail detail(Long id) {
            Subject s = find(subjects.findById(id), "Học phần không tồn tại.");
            Detail d = new Detail();
            d.setTitle(s.getName());
            d.getItems().add(new KV("Mã học phần", s.getCode()));
            d.getItems().add(new KV("Tên học phần", s.getName()));
            d.getItems().add(new KV("Số tín chỉ", String.valueOf(s.getCredits())));
            d.getItems().add(new KV("Loại", s.getType().getLabel()));
            d.getItems().add(new KV("Khoa", s.getFaculty().getName()));
            d.getItems().add(
                    new KV("Tiên quyết", s.getPrerequisite() == null ? "Không có" : s.getPrerequisite().getName()));
            d.setRelatedTitle("Lớp học phần đã mở");
            d.setRelatedHeaders(List.of("Mã lớp", "Học kỳ", "Giảng viên", "Lịch học"));
            d.setRelatedBase("/admin/sections");
            for (CourseSection cs : sections.findAll()) {
                if (cs.getSubject().getId().equals(s.getId())) {
                    d.getRelated().add(new Row(cs.getId(), Arrays.asList(cs.getCode(), cs.getSemester().getCode(),
                            cs.getLecturer() == null ? "—" : cs.getLecturer().getFullName(),
                            cs.getDayLabel() + ", " + cs.getPeriodLabel())));
                }
            }
            return d;
        }
    }

    // =====================================================================
    // Học kỳ (kèm cấu hình đợt đăng ký)
    // =====================================================================
    @Component
    public static class SemesterAdmin implements EntityAdmin {
        private final SemesterRepository semesters;
        private final CourseSectionRepository sections;

        public SemesterAdmin(SemesterRepository semesters, CourseSectionRepository sections) {
            this.semesters = semesters;
            this.sections = sections;
        }

        public String key() {
            return "semesters";
        }

        public String title() {
            return "Quản lý học kỳ";
        }

        public String itemName() {
            return "học kỳ";
        }

        public List<String> headers() {
            return List.of("Mã HK", "Tên học kỳ", "Năm học", "Đợt đăng ký", "Đang mở");
        }

        public List<Row> rows(String q, String filter) {
            List<Row> out = new ArrayList<>();
            for (Semester s : semesters.findAllByOrderByCodeDesc()) {
                if (matches(q, s.getCode(), s.getName(), s.getAcademicYear())) {
                    out.add(new Row(s.getId(), Arrays.asList(s.getCode(), s.getName(), s.getAcademicYear(),
                            s.getRegStart() + " → " + s.getRegEnd(), yesNo(s.isActive()))));
                }
            }
            return out;
        }

        public List<Field> fields(Long id, Map<String, String> v) {
            Semester s = id == null ? new Semester() : find(semesters.findById(id), "Học kỳ không tồn tại.");
            Field code = text("code", "Mã học kỳ", val(v, "code", s.getCode()), true);
            code.setReadonly(id != null);
            return List.of(code,
                    text("name", "Tên học kỳ", val(v, "name", s.getName()), true),
                    text("academicYear", "Năm học (ví dụ 2024-2025)", val(v, "academicYear", s.getAcademicYear()),
                            true),
                    date("regStart", "Bắt đầu đăng ký", val(v, "regStart", s.getRegStart()), true),
                    date("regEnd", "Kết thúc đăng ký", val(v, "regEnd", s.getRegEnd()), true),
                    number("minCredits", "Tín chỉ tối thiểu",
                            val(v, "minCredits", id == null ? "14" : s.getMinCredits()), true),
                    number("maxCredits", "Tín chỉ tối đa", val(v, "maxCredits", id == null ? "24" : s.getMaxCredits()),
                            true),
                    checkbox("active", "Đặt làm học kỳ đang đăng ký",
                            v == null ? s.isActive() : "true".equals(v.get("active"))));
        }

        @Transactional
        public void save(Long id, Map<String, String> p) {
            Semester s;
            if (id == null) {
                String code = req(p, "code", "mã học kỳ");
                if (semesters.findAllByOrderByCodeDesc().stream().anyMatch(x -> x.getCode().equalsIgnoreCase(code))) {
                    throw new BusinessException("Mã học kỳ đã tồn tại.");
                }
                s = new Semester();
                s.setCode(code);
            } else {
                s = find(semesters.findById(id), "Học kỳ không tồn tại.");
            }
            s.setName(req(p, "name", "tên học kỳ"));
            s.setAcademicYear(req(p, "academicYear", "năm học"));
            LocalDate start = dateOf(p, "regStart", "ngày bắt đầu đăng ký");
            LocalDate end = dateOf(p, "regEnd", "ngày kết thúc đăng ký");
            if (end.isBefore(start))
                throw new BusinessException("Ngày kết thúc đăng ký phải sau ngày bắt đầu.");
            s.setRegStart(start);
            s.setRegEnd(end);
            int min = intOf(p, "minCredits", "Tín chỉ tối thiểu");
            int max = intOf(p, "maxCredits", "Tín chỉ tối đa");
            if (min < 0 || max < min)
                throw new BusinessException("Tín chỉ tối đa phải lớn hơn hoặc bằng tối thiểu.");
            s.setMinCredits(min);
            s.setMaxCredits(max);
            boolean active = "true".equals(p.get("active"));
            s.setActive(active);
            Semester saved = semesters.save(s);
            if (active) {
                for (Semester other : semesters.findAll()) {
                    if (!other.getId().equals(saved.getId()) && other.isActive()) {
                        other.setActive(false);
                        semesters.save(other);
                    }
                }
            }
        }

        public void delete(Long id) {
            semesters.delete(find(semesters.findById(id), "Học kỳ không tồn tại."));
        }

        public Detail detail(Long id) {
            Semester s = find(semesters.findById(id), "Học kỳ không tồn tại.");
            Detail d = new Detail();
            d.setTitle(s.getName() + " (" + s.getCode() + ")");
            d.getItems().add(new KV("Mã học kỳ", s.getCode()));
            d.getItems().add(new KV("Năm học", s.getAcademicYear()));
            d.getItems().add(new KV("Đợt đăng ký", s.getRegStart() + " → " + s.getRegEnd()));
            d.getItems().add(new KV("Tín chỉ tối thiểu / tối đa", s.getMinCredits() + " / " + s.getMaxCredits()));
            d.getItems().add(new KV("Đang đăng ký", yesNo(s.isActive())));
            d.setRelatedTitle("Lớp học phần trong học kỳ");
            d.setRelatedHeaders(List.of("Mã lớp", "Học phần", "Sĩ số", "Lịch học"));
            d.setRelatedBase("/admin/sections");
            for (CourseSection cs : sections.findAll()) {
                if (cs.getSemester() != null && cs.getSemester().getId().equals(s.getId())) {
                    String subjLabel = cs.getSubject() != null ? (cs.getSubject().getCode() + " - " + cs.getSubject().getName()) : "—";
                    String capLabel = cs.getCapacity() + " SV";
                    String schedLabel = cs.getDayLabel() + ", " + cs.getPeriodLabel() + (cs.getRoom() != null ? " (" + cs.getRoom() + ")" : "");
                    d.getRelated().add(new Row(cs.getId(), Arrays.asList(cs.getCode(), subjLabel, capLabel, schedLabel)));
                }
            }
            return d;
        }
    }

    // =====================================================================
    // Lớp học phần
    // =====================================================================
    @Component
    public static class SectionAdmin implements EntityAdmin {
        private final CourseSectionRepository sections;
        private final SubjectRepository subjects;
        private final SemesterRepository semesters;
        private final LecturerRepository lecturers;
        private final EnrollmentRepository enrollments;

        public SectionAdmin(CourseSectionRepository sections, SubjectRepository subjects, SemesterRepository semesters,
                LecturerRepository lecturers, EnrollmentRepository enrollments) {
            this.sections = sections;
            this.subjects = subjects;
            this.semesters = semesters;
            this.lecturers = lecturers;
            this.enrollments = enrollments;
        }

        public String key() {
            return "sections";
        }

        public String title() {
            return "Quản lý lớp học phần";
        }

        public String itemName() {
            return "lớp học phần";
        }

        public List<String> headers() {
            return List.of("Mã lớp", "Học phần", "Học kỳ", "Giảng viên", "Lịch học", "Sĩ số");
        }

        public String filterLabel() {
            return "Học kỳ";
        }

        public List<Opt> filterOptions() {
            List<Opt> out = new ArrayList<>();
            for (Semester s : semesters.findAllByOrderByCodeDesc())
                out.add(new Opt(s.getId().toString(), s.getCode()));
            return out;
        }

        public List<Row> rows(String q, String filter) {
            Long semId = filter == null || filter.isBlank() ? null : Long.valueOf(filter);
            List<Row> out = new ArrayList<>();
            for (CourseSection cs : sections.findAll(org.springframework.data.domain.Sort.by("code"))) {
                if (semId != null && !cs.getSemester().getId().equals(semId))
                    continue;
                if (!matches(q, cs.getCode(), cs.getSubject().getName()))
                    continue;
                long n = enrollments.countBySectionAndStatus(cs, EnrollmentStatus.REGISTERED);
                out.add(new Row(cs.getId(), Arrays.asList(cs.getCode(), cs.getSubject().getName(),
                        cs.getSemester().getCode(),
                        cs.getLecturer() == null ? "Chưa phân công" : cs.getLecturer().getFullName(),
                        cs.getDayLabel() + ", " + cs.getPeriodLabel(), n + "/" + cs.getCapacity())));
            }
            return out;
        }

        public List<Field> fields(Long id, Map<String, String> v) {
            CourseSection cs = id == null ? new CourseSection()
                    : find(sections.findById(id), "Lớp học phần không tồn tại.");
            List<Opt> subOpts = new ArrayList<>();
            for (Subject s : subjects.findAllByOrderByCodeAsc())
                subOpts.add(new Opt(s.getId().toString(), s.getCode() + " - " + s.getName()));
            List<Opt> semOpts = new ArrayList<>();
            for (Semester s : semesters.findAllByOrderByCodeDesc())
                semOpts.add(new Opt(s.getId().toString(), s.getCode() + " - " + s.getName()));
            List<Opt> lecOpts = new ArrayList<>();
            for (Lecturer l : lecturers.findAllByOrderByCodeAsc())
                lecOpts.add(new Opt(l.getId().toString(), l.getCode() + " - " + l.getFullName()));
            List<Opt> dayOpts = new ArrayList<>();
            for (int d = 2; d <= 8; d++)
                dayOpts.add(new Opt(String.valueOf(d), d == 8 ? "Chủ nhật" : "Thứ " + d));
            Field code = text("code", "Mã lớp học phần", val(v, "code", cs.getCode()), true);
            code.setReadonly(id != null);
            return List.of(code,
                    select("subjectId", "Học phần",
                            val(v, "subjectId", cs.getSubject() == null ? null : cs.getSubject().getId()),
                            true, blankOption(subOpts, "-- Chọn học phần --")),
                    select("semesterId", "Học kỳ",
                            val(v, "semesterId", cs.getSemester() == null ? null : cs.getSemester().getId()),
                            true, blankOption(semOpts, "-- Chọn học kỳ --")),
                    select("lecturerId", "Giảng viên phụ trách",
                            val(v, "lecturerId", cs.getLecturer() == null ? null : cs.getLecturer().getId()),
                            false, blankOption(lecOpts, "-- Chưa phân công --")),
                    number("capacity", "Sĩ số tối đa", val(v, "capacity", id == null ? "60" : cs.getCapacity()), true),
                    select("dayOfWeek", "Thứ học", val(v, "dayOfWeek", id == null ? "2" : cs.getDayOfWeek()), true,
                            dayOpts),
                    number("startPeriod", "Tiết bắt đầu", val(v, "startPeriod", id == null ? "1" : cs.getStartPeriod()),
                            true),
                    number("endPeriod", "Tiết kết thúc", val(v, "endPeriod", id == null ? "3" : cs.getEndPeriod()),
                            true),
                    text("room", "Phòng học", val(v, "room", cs.getRoom()), false));
        }

        @Transactional
        public void save(Long id, Map<String, String> p) {
            CourseSection cs;
            if (id == null) {
                String code = req(p, "code", "mã lớp học phần");
                if (sections.findAll().stream().anyMatch(x -> x.getCode().equalsIgnoreCase(code))) {
                    throw new BusinessException("Mã lớp học phần đã tồn tại.");
                }
                cs = new CourseSection();
                cs.setCode(code);
            } else {
                cs = find(sections.findById(id), "Lớp học phần không tồn tại.");
            }
            Long subId = longOpt(p, "subjectId");
            Long semId = longOpt(p, "semesterId");
            if (subId == null)
                throw new BusinessException("Vui lòng chọn học phần.");
            if (semId == null)
                throw new BusinessException("Vui lòng chọn học kỳ.");
            cs.setSubject(find(subjects.findById(subId), "Học phần không tồn tại."));
            cs.setSemester(find(semesters.findById(semId), "Học kỳ không tồn tại."));
            Long lecId = longOpt(p, "lecturerId");
            cs.setLecturer(lecId == null ? null : find(lecturers.findById(lecId), "Giảng viên không tồn tại."));
            int capacity = intOf(p, "capacity", "Sĩ số tối đa");
            int day = intOf(p, "dayOfWeek", "Thứ học");
            int start = intOf(p, "startPeriod", "Tiết bắt đầu");
            int end = intOf(p, "endPeriod", "Tiết kết thúc");
            if (capacity < 1)
                throw new BusinessException("Sĩ số tối đa phải lớn hơn 0.");
            if (day < 2 || day > 8)
                throw new BusinessException("Thứ học không hợp lệ.");
            if (start < 1 || end > 12 || start > end)
                throw new BusinessException("Tiết học không hợp lệ (1-12, bắt đầu ≤ kết thúc).");
            if (cs.getId() != null && capacity < enrollments.countBySectionAndStatus(cs, EnrollmentStatus.REGISTERED)) {
                throw new BusinessException("Sĩ số tối đa không thể nhỏ hơn số sinh viên đã đăng ký.");
            }
            cs.setCapacity(capacity);
            cs.setDayOfWeek(day);
            cs.setStartPeriod(start);
            cs.setEndPeriod(end);
            cs.setRoom(opt(p, "room"));
            sections.save(cs);
        }

        @Transactional
        public void delete(Long id) {
            CourseSection cs = find(sections.findById(id), "Lớp học phần không tồn tại.");
            enrollments.deleteAll(enrollments.findRoster(cs, EnrollmentStatus.REGISTERED));
            sections.delete(cs);
        }

        public Detail detail(Long id) {
            CourseSection cs = find(sections.findById(id), "Lớp học phần không tồn tại.");
            Detail d = new Detail();
            d.setTitle(cs.getCode());
            d.getItems().add(new KV("Học phần", cs.getSubject().getName() + " (" + cs.getSubject().getCode() + ")"));
            d.getItems().add(new KV("Học kỳ", cs.getSemester().getCode()));
            d.getItems().add(
                    new KV("Giảng viên", cs.getLecturer() == null ? "Chưa phân công" : cs.getLecturer().getFullName()));
            d.getItems().add(new KV("Lịch học", cs.getDayLabel() + ", " + cs.getPeriodLabel()));
            d.getItems().add(new KV("Phòng", nz(cs.getRoom())));
            d.getItems().add(new KV("Sĩ số",
                    enrollments.countBySectionAndStatus(cs, EnrollmentStatus.REGISTERED) + "/" + cs.getCapacity()));
            d.setRelatedTitle("Danh sách sinh viên đã đăng ký");
            d.setRelatedHeaders(List.of("MSSV", "Họ và tên", "Đăng ký lúc"));
            d.setRelatedBase("/admin/students");
            for (Enrollment e : enrollments.findRoster(cs, EnrollmentStatus.REGISTERED)) {
                d.getRelated().add(new Row(e.getStudent().getId(), Arrays.asList(e.getStudent().getCode(),
                        e.getStudent().getFullName(), dt(e.getRegisteredAt()))));
            }
            return d;
        }
    }

    // =====================================================================
    // Tài khoản
    // =====================================================================
    @Component
    public static class AccountAdmin implements EntityAdmin {
        private final UserRepository users;
        private final StudentRepository students;
        private final LecturerRepository lecturers;
        private final AccountService accounts;

        public AccountAdmin(UserRepository users, StudentRepository students, LecturerRepository lecturers,
                AccountService accounts) {
            this.users = users;
            this.students = students;
            this.lecturers = lecturers;
            this.accounts = accounts;
        }

        public String key() {
            return "accounts";
        }

        public String title() {
            return "Quản lý tài khoản";
        }

        public String itemName() {
            return "tài khoản";
        }

        public boolean viewable() {
            return false;
        }

        public List<String> headers() {
            return List.of("Tên đăng nhập", "Họ và tên", "Vai trò", "Trạng thái");
        }

        public List<Row> rows(String q, String filter) {
            List<Row> out = new ArrayList<>();
            for (User u : users.findAll(org.springframework.data.domain.Sort.by("username"))) {
                if (matches(q, u.getUsername(), u.getFullName())) {
                    out.add(new Row(u.getId(), Arrays.asList(u.getUsername(), u.getFullName(),
                            u.getRole().getLabel(), u.isEnabled() ? "Hoạt động" : "Đã khóa")));
                }
            }
            return out;
        }

        public List<Field> fields(Long id, Map<String, String> v) {
            User u = id == null ? new User() : find(users.findById(id), "Tài khoản không tồn tại.");
            List<Opt> roles = new ArrayList<>();
            for (Role r : Role.values())
                roles.add(new Opt(r.name(), r.getLabel()));
            Field username = text("username", "Tên đăng nhập", val(v, "username", u.getUsername()), true);
            username.setReadonly(id != null);
            return List.of(username,
                    text("fullName", "Họ và tên", val(v, "fullName", u.getFullName()), true),
                    email("email", "Email", val(v, "email", u.getEmail())),
                    text("phone", "Số điện thoại", val(v, "phone", u.getPhone()), false),
                    select("role", "Vai trò", val(v, "role", u.getRole() == null ? "STUDENT" : u.getRole().name()),
                            true, roles),
                    checkbox("enabled", "Tài khoản đang hoạt động",
                            v == null ? u.isEnabled() : "true".equals(v.get("enabled"))),
                    password("password", id == null ? "Mật khẩu ban đầu" : "Mật khẩu mới (để trống nếu không đổi)",
                            id == null));
        }

        @Transactional
        public void save(Long id, Map<String, String> p) {
            User u;
            String pwd = opt(p, "password");
            if (id == null) {
                String username = req(p, "username", "tên đăng nhập");
                if (users.existsByUsername(username))
                    throw new BusinessException("Tên đăng nhập đã tồn tại.");
                u = new User();
                u.setUsername(username);
                if (pwd == null)
                    throw new BusinessException("Vui lòng nhập mật khẩu ban đầu.");
            } else {
                u = find(users.findById(id), "Tài khoản không tồn tại.");
            }
            String email = opt(p, "email");
            if (email != null && !email.equalsIgnoreCase(u.getEmail()) && users.existsByEmail(email)) {
                throw new BusinessException("Email đã được sử dụng bởi tài khoản khác.");
            }
            u.setFullName(req(p, "fullName", "họ và tên"));
            u.setEmail(email);
            u.setPhone(opt(p, "phone"));
            u.setRole(Role.valueOf(req(p, "role", "vai trò")));
            u.setEnabled("true".equals(p.get("enabled")));
            if (pwd != null) {
                accounts.validateNewPassword(pwd, pwd);
                u.setPassword(accounts.encode(pwd));
            }
            users.save(u);
        }

        @Transactional
        public void delete(Long id) {
            User u = find(users.findById(id), "Tài khoản không tồn tại.");
            students.findByUser(u).ifPresent(s -> {
                s.setUser(null);
                students.save(s);
            });
            lecturers.findByUser(u).ifPresent(l -> {
                l.setUser(null);
                lecturers.save(l);
            });
            users.delete(u);
        }
    }

    // =====================================================================
    // Đăng ký học phần (tất cả đăng ký, có thể hủy)
    // =====================================================================
    @Component
    public static class EnrollmentAdmin implements EntityAdmin {
        private final EnrollmentRepository enrollments;
        private final SemesterRepository semesters;

        public EnrollmentAdmin(EnrollmentRepository enrollments, SemesterRepository semesters) {
            this.enrollments = enrollments;
            this.semesters = semesters;
        }

        public String key() {
            return "enrollments";
        }

        public String title() {
            return "Quản lý đăng ký học phần";
        }

        public String itemName() {
            return "đăng ký";
        }

        public boolean creatable() {
            return false;
        }

        public boolean editable() {
            return false;
        }

        public boolean viewable() {
            return false;
        }

        public String deleteLabel() {
            return "Hủy đăng ký";
        }

        public List<String> headers() {
            return List.of("MSSV", "Họ và tên", "Lớp", "Học phần", "Trạng thái", "Đăng ký lúc");
        }

        public String filterLabel() {
            return "Học kỳ";
        }

        public List<Opt> filterOptions() {
            List<Opt> out = new ArrayList<>();
            for (Semester s : semesters.findAllByOrderByCodeDesc())
                out.add(new Opt(s.getId().toString(), s.getCode()));
            return out;
        }

        public List<Row> rows(String q, String filter) {
            Long semId = filter == null || filter.isBlank() ? null : Long.valueOf(filter);
            List<Row> out = new ArrayList<>();
            for (Enrollment e : enrollments.findAllWithDetails()) {
                if (semId != null && !e.getSection().getSemester().getId().equals(semId))
                    continue;
                if (!matches(q, e.getStudent().getCode(), e.getStudent().getFullName(), e.getSection().getCode()))
                    continue;
                out.add(new Row(e.getId(), Arrays.asList(e.getStudent().getCode(), e.getStudent().getFullName(),
                        e.getSection().getCode(), e.getSection().getSubject().getName(),
                        e.getStatus().getLabel(), dt(e.getRegisteredAt()))));
            }
            return out;
        }

        public List<Field> fields(Long id, Map<String, String> v) {
            return List.of();
        }

        public void save(Long id, Map<String, String> p) {
            throw new BusinessException("Không hỗ trợ.");
        }

        @Transactional
        public void delete(Long id) {
            Enrollment e = find(enrollments.findById(id), "Đăng ký không tồn tại.");
            e.setStatus(EnrollmentStatus.CANCELLED);
            enrollments.save(e);
        }
    }

    // =====================================================================
    // Thống kê báo cáo: sĩ số từng lớp (chỉ đọc)
    // =====================================================================
    @Component
    public static class ReportAdmin implements EntityAdmin {
        private final CourseSectionRepository sections;
        private final EnrollmentRepository enrollments;
        private final SemesterRepository semesters;

        public ReportAdmin(CourseSectionRepository sections, EnrollmentRepository enrollments,
                SemesterRepository semesters) {
            this.sections = sections;
            this.enrollments = enrollments;
            this.semesters = semesters;
        }

        public String key() {
            return "reports";
        }

        public String title() {
            return "Thống kê báo cáo";
        }

        public String itemName() {
            return "báo cáo";
        }

        public boolean creatable() {
            return false;
        }

        public boolean editable() {
            return false;
        }

        public boolean deletable() {
            return false;
        }

        public List<String> headers() {
            return List.of("Mã lớp", "Học phần", "Học kỳ", "Đã đăng ký", "Sức chứa", "Tỷ lệ lấp đầy");
        }

        public String filterLabel() {
            return "Học kỳ";
        }

        public List<Opt> filterOptions() {
            List<Opt> out = new ArrayList<>();
            for (Semester s : semesters.findAllByOrderByCodeDesc())
                out.add(new Opt(s.getId().toString(), s.getCode()));
            return out;
        }

        public List<Row> rows(String q, String filter) {
            Long semId = filter == null || filter.isBlank() ? null : Long.valueOf(filter);
            List<Row> out = new ArrayList<>();
            for (CourseSection cs : sections.findAll(org.springframework.data.domain.Sort.by("code"))) {
                if (semId != null && !cs.getSemester().getId().equals(semId))
                    continue;
                if (!matches(q, cs.getCode(), cs.getSubject().getName()))
                    continue;
                long n = enrollments.countBySectionAndStatus(cs, EnrollmentStatus.REGISTERED);
                long pct = cs.getCapacity() == 0 ? 0 : Math.round(n * 100.0 / cs.getCapacity());
                out.add(new Row(cs.getId(), Arrays.asList(cs.getCode(), cs.getSubject().getName(),
                        cs.getSemester().getCode(), String.valueOf(n), String.valueOf(cs.getCapacity()), pct + "%"),
                        "/admin/sections/" + cs.getId()));
            }
            return out;
        }

        public List<Field> fields(Long id, Map<String, String> v) {
            return List.of();
        }

        public void save(Long id, Map<String, String> p) {
            throw new BusinessException("Không hỗ trợ.");
        }

        public void delete(Long id) {
            throw new BusinessException("Không hỗ trợ.");
        }
    }
}
