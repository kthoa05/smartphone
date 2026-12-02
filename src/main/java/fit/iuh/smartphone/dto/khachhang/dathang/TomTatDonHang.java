package fit.iuh.smartphone.dto.khachhang.dathang;

import fit.iuh.smartphone.dto.khachhang.giohang.DongGioHang;
import fit.iuh.smartphone.entity.khuyenmai.KhuyenMai;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Kết quả tính tiền đơn (dùng chung cho xem trước trên trang đặt hàng và lúc tạo đơn thật).
 * tongThanhToan = tamTinh - tienGiam + phiVanChuyen.
 */
public record TomTatDonHang(
        List<DongGioHang> dongs,
        BigDecimal tamTinh,
        KhuyenMai khuyenMai,              // null nếu không áp mã / mã lỗi
        String loiKhuyenMai,              // lý do mã không áp được (hiện cho khách), null nếu OK
        BigDecimal tienGiam,
        Map<Long, BigDecimal> phanBoGiam, // phienBanId -> phần voucher của dòng đó
        BigDecimal phiVanChuyen,
        BigDecimal tongThanhToan
) {
    public int tongSoLuong() {
        return dongs.stream().mapToInt(DongGioHang::soLuong).sum();
    }

    /** Tiết kiệm = giảm giá phiên bản + voucher. */
    public BigDecimal tietKiem() {
        var giamPhienBan = dongs.stream()
                .map(d -> d.giaNiemYet().subtract(d.donGia()).multiply(BigDecimal.valueOf(d.soLuong())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return giamPhienBan.add(tienGiam);
    }

    public boolean datDuoc() {
        return !dongs.isEmpty() && dongs.stream().allMatch(DongGioHang::datDuoc);
    }
}
