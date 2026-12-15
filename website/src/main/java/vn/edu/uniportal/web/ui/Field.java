package vn.edu.uniportal.web.ui;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Một trường trong form CRUD dùng chung. type: text | email | number | date | password | select | checkbox | textarea. */
@Getter
@Setter
public class Field {
    private String name;
    private String label;
    private String type;
    private String value;
    private boolean required;
    private boolean readonly;
    private List<Opt> options = new ArrayList<>();
}
