package vn.edu.uniportal.web.ui;

import lombok.AllArgsConstructor;
import lombok.Getter;
import vn.edu.uniportal.domain.CourseSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/** Nhóm các buổi học theo thứ trong tuần (dùng cho thời khóa biểu). */
@Getter
@AllArgsConstructor
public class DayGroup<T> {
    private final String label;
    private final List<T> items;

    public static String dayLabel(int day) {
        return day == 8 ? "Chủ nhật" : "Thứ " + day;
    }

    /** Gom các mục theo thứ học, sắp xếp từ thứ 2 đến chủ nhật. */
    public static <T> List<DayGroup<T>> group(List<T> items, Function<T, CourseSection> section) {
        Map<Integer, List<T>> byDay = new TreeMap<>();
        for (T it : items) {
            byDay.computeIfAbsent(section.apply(it).getDayOfWeek(), k -> new ArrayList<>()).add(it);
        }
        List<DayGroup<T>> out = new ArrayList<>();
        for (Map.Entry<Integer, List<T>> e : byDay.entrySet()) {
            out.add(new DayGroup<>(dayLabel(e.getKey()), e.getValue()));
        }
        return out;
    }
}
