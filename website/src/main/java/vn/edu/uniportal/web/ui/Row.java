package vn.edu.uniportal.web.ui;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** Một dòng trong bảng danh sách: id bản ghi, các ô hiển thị, và (tùy chọn) đường dẫn xem chi tiết riêng. */
@Getter
@AllArgsConstructor
public class Row {
    private final Long id;
    private final List<String> cells;
    private final String link;

    public Row(Long id, List<String> cells) {
        this(id, cells, null);
    }
}
