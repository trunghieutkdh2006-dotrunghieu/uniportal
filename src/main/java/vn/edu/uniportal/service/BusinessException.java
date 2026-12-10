package vn.edu.uniportal.service;

/** Lỗi nghiệp vụ có thể hiển thị trực tiếp cho người dùng. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
