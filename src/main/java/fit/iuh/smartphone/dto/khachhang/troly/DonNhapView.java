package fit.iuh.smartphone.dto.khachhang.troly;

import java.math.BigDecimal;

/** The xac nhan don nhap trong khung chat. Gia tinh lai tu MariaDB moi lan hien. */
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
