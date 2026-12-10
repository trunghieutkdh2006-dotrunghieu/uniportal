package vn.edu.uniportal.domain;

public enum EnrollmentStatus {
    REGISTERED("Đã đăng ký"), CANCELLED("Đã hủy");

    private final String label;

    EnrollmentStatus(String label) { this.label = label; }

    public String getLabel() { return label; }
}
