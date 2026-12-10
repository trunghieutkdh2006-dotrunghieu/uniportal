package vn.edu.uniportal.web.ui;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Dữ liệu cho màn hình chi tiết: thông tin chính và (tùy chọn) một bảng liên quan. */
@Getter
@Setter
public class Detail {
    private String title;
    private List<KV> items = new ArrayList<>();
    private String relatedTitle;
    private List<String> relatedHeaders = new ArrayList<>();
    private List<Row> related = new ArrayList<>();
    /** Tiền tố đường dẫn để mở bản ghi liên quan, ví dụ /admin/sections. */
    private String relatedBase;
}
