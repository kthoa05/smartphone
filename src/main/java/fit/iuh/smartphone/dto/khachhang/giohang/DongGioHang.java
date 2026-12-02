package fit.iuh.smartphone.dto.khachhang.giohang;

import java.math.BigDecimal;

/**
 * 1 dòng trong giỏ hàng đã gộp giá/tồn HIỆN TẠI từ MariaDB + ảnh từ MongoDB.
 * Giỏ (Session) chỉ giữ phienBanId -> soLuong; không bao giờ tin giá từ Session.
 */
public record DongGioHang(
        Long phienBanId,
        Long sanPhamId,
        String tenSanPham,
        String nhanPhienBan,    // vd "Đen / 8GB / 256GB"
        String anh,             // có thể null
        BigDecimal giaNiemYet,  // phien_ban.gia
        BigDecimal donGia,      // giá bán thực tế (gia_giam nếu có)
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

    /** Dòng hợp lệ để đặt: còn bán và đủ tồn. */
    public boolean datDuoc() {
        return dangBan && soLuong <= tonKho;
    }
}
