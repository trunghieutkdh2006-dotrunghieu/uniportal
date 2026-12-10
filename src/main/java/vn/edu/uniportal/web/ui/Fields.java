package vn.edu.uniportal.web.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Các hàm tiện ích tạo Field và giá trị mặc định khi render lại form có lỗi. */
public final class Fields {

    private Fields() {}

    /** Ưu tiên giá trị người dùng vừa nhập (nếu form bị lỗi), sau đó đến giá trị trong DB. */
    public static String val(Map<String, String> p, String name, Object dbValue) {
        if (p != null && p.containsKey(name)) {
            return p.get(name) == null ? "" : p.get(name);
        }
        return dbValue == null ? "" : dbValue.toString();
    }

    public static Field text(String name, String label, String value, boolean required) {
        return make(name, label, "text", value, required);
    }

    public static Field textarea(String name, String label, String value, boolean required) {
        return make(name, label, "textarea", value, required);
    }

    public static Field email(String name, String label, String value) {
        return make(name, label, "email", value, false);
    }

    public static Field number(String name, String label, String value, boolean required) {
        return make(name, label, "number", value, required);
    }

    public static Field date(String name, String label, String value, boolean required) {
        return make(name, label, "date", value, required);
    }

    public static Field password(String name, String label, boolean required) {
        return make(name, label, "password", "", required);
    }

    public static Field checkbox(String name, String label, boolean checked) {
        return make(name, label, "checkbox", checked ? "true" : "false", false);
    }

    public static Field select(String name, String label, String value, boolean required, List<Opt> options) {
        Field f = make(name, label, "select", value, required);
        f.setOptions(options);
        return f;
    }

    public static Field readonly(Field f) {
        f.setReadonly(true);
        return f;
    }

    public static List<Opt> blankOption(List<Opt> opts, String blankLabel) {
        List<Opt> out = new ArrayList<>();
        out.add(new Opt("", blankLabel));
        out.addAll(opts);
        return out;
    }

    /** Kiểm tra từ khóa tìm kiếm không phân biệt hoa thường với nhiều trường. */
    public static boolean matches(String q, String... fields) {
        if (q == null || q.isBlank()) return true;
        String needle = q.trim().toLowerCase(Locale.ROOT);
        for (String f : fields) {
            if (f != null && f.toLowerCase(Locale.ROOT).contains(needle)) return true;
        }
        return false;
    }

    public static String nz(Object o) {
        return o == null ? "—" : o.toString();
    }

    public static String trimOrNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static Field make(String name, String label, String type, String value, boolean required) {
        Field f = new Field();
        f.setName(name);
        f.setLabel(label);
        f.setType(type);
        f.setValue(value == null ? "" : value);
        f.setRequired(required);
        return f;
    }
}
