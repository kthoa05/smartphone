package fit.iuh.smartphone.service.chung;

/** Lỗi nghiệp vụ có thông báo thân thiện để hiện cho người dùng (hết hàng, mã giảm giá không hợp lệ...). */
public class NghiepVuException extends RuntimeException {

    /** message là câu tiếng Việt hiện thẳng cho người dùng. Là RuntimeException nên ném ra trong @Transactional sẽ rollback. */
    public NghiepVuException(String message) {
        super(message);
    }
}
