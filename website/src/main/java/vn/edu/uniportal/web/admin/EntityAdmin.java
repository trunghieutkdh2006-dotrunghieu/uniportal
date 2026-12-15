package vn.edu.uniportal.web.admin;

import vn.edu.uniportal.web.ui.Detail;
import vn.edu.uniportal.web.ui.Field;
import vn.edu.uniportal.web.ui.Opt;
import vn.edu.uniportal.web.ui.Row;

import java.util.List;
import java.util.Map;

/** Mô tả một nhóm dữ liệu quản trị (danh mục) cho khung CRUD dùng chung. */
public interface EntityAdmin {

    /** Khóa đường dẫn, ví dụ "students" -> /admin/students. */
    String key();

    String title();

    String itemName();

    default boolean creatable() { return true; }

    default boolean editable() { return true; }

    default boolean deletable() { return true; }

    default boolean viewable() { return true; }

    default String deleteLabel() { return "Xóa"; }

    List<String> headers();

    /** filter: giá trị bộ lọc tùy chọn (ví dụ id học kỳ). */
    List<Row> rows(String q, String filter);

    default String filterLabel() { return null; }

    default List<Opt> filterOptions() { return List.of(); }

    /** id == null: form tạo mới. values: giá trị người dùng đã nhập khi form bị lỗi (có thể null). */
    List<Field> fields(Long id, Map<String, String> values);

    /** Ném BusinessException nếu dữ liệu không hợp lệ. */
    void save(Long id, Map<String, String> params);

    void delete(Long id);

    default Detail detail(Long id) {
        throw new UnsupportedOperationException();
    }
}
