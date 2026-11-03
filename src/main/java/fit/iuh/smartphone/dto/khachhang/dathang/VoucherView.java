package fit.iuh.smartphone.dto.khachhang.dathang;

import java.math.BigDecimal;

/** Ket qua kiem tra 1 voucher voi gio hang hien tai. */
public record VoucherView(
        String maKhuyenMai,
        String tenKhuyenMai,
        String moTa,
        boolean hopLe,
        String lyDo,            // ly do khong dung duoc (khi hopLe = false)
        BigDecimal giam,        // so tien se giam (khi hopLe = true)
        boolean dangApDung
) {
}