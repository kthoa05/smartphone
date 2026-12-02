package fit.iuh.smartphone.dto.khachhang.troly;

import java.math.BigDecimal;

/** Thẻ xác nhận đơn nháp trong khung chat. Giá tính lại từ MariaDB mỗi lần hiện. */
public record DonNhapView(
        String tenSanPham,
        String phienBan,
        int soLuong,
        BigDecimal tamTinh,
        BigDecimal phiVanChuyen,
        BigDecimal tongThanhToan,
        String nguoiNhan,
        String diaChi
) {
}
