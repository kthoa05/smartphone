package fit.iuh.smartphone.dto.khachhang.giohang;

import java.math.BigDecimal;

/**
 * 1 dong trong gio hang da gop gia/ton HIEN TAI tu MariaDB + anh tu MongoDB.
 * Gio (Session) chi giu phienBanId -> soLuong; khong bao gio tin gia tu Session.
 */
public record DongGioHang(
        Long phienBanId,
        Long sanPhamId,
        String tenSanPham,
        String nhanPhienBan,    // vd "Den / 8GB / 256GB"
        String anh,             // co the null
        BigDecimal giaNiemYet,  // phien_ban.gia
        BigDecimal donGia,      // gia ban thuc te (gia_giam neu co)
        int soLuong,
        int tonKho,
        boolean dangBan
) {
    public BigDecimal thanhTien() {
        return donGia.multiply(BigDecimal.valueOf(soLuong));
    }

    public boolean coGiamGia() {
        return donGia.compareTo(giaNiemYet) < 0;
    }

    /** Dong hop le de dat: con ban va du ton. */
    public boolean datDuoc() {
        return dangBan && soLuong <= tonKho;
    }
}
