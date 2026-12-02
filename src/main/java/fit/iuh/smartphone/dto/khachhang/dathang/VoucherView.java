package fit.iuh.smartphone.dto.khachhang.dathang;

import java.math.BigDecimal;

/** Kết quả kiểm tra 1 voucher với giỏ hàng hiện tại. */
public record VoucherView(
        String maKhuyenMai,
        String tenKhuyenMai,
        String moTa,
        boolean hopLe,
        String lyDo,            // lý do không dùng được (khi hopLe = false)
        BigDecimal giam,        // số tiền sẽ giảm (khi hopLe = true)
        boolean dangApDung
) {
}