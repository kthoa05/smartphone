package fit.iuh.smartphone.service.chung;

/** Lỗi nghiệp vụ có thông báo thân thiện để hiện cho người dùng (hết hàng, mã giảm giá không hợp lệ...). */
public class NghiepVuException extends RuntimeException {

    public NghiepVuException(String message) {
        super(message);
    }
}
