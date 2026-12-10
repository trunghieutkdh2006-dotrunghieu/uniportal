package vn.edu.uniportal.domain;

public enum SubjectType {
    REQUIRED("Bắt buộc"), ELECTIVE("Tự chọn");

    private final String label;

    SubjectType(String label) { this.label = label; }

    public String getLabel() { return label; }
}
