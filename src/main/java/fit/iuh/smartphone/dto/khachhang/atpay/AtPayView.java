package fit.iuh.smartphone.dto.khachhang.atpay;

import fit.iuh.smartphone.entity.atpay.GiaoDichAtPay;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;

/**
 * Du lieu trang AT Pay. Tong da nhan / da dung / so giao dich tinh tren TOAN BO lich su (khong phu thuoc bo loc);
 * giaoDichs la trang da loc.
 */
public record AtPayView(
        BigDecimal soDu,
        BigDecimal tongDaNhan,   // tong tien cong tu cac yeu cau tra hang
        BigDecimal tongDaDung,   // tong tien da tru vao don (da tinh lai phan hoan khi huy don)
        long soGiaoDich,
        Page<GiaoDichAtPay> giaoDichs
) {
}
