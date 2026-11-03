package fit.iuh.smartphone.dto.khachhang.dathang;

import fit.iuh.smartphone.dto.khachhang.giohang.DongGioHang;
import fit.iuh.smartphone.entity.khuyenmai.KhuyenMai;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Ket qua tinh tien don (dung chung cho xem truoc tren trang dat hang va luc tao don that).
 * tongThanhToan = tamTinh - tienGiam + phiVanChuyen.
 */
public record TomTatDonHang(
        List<DongGioHang> dongs,
        BigDecimal tamTinh,
        KhuyenMai khuyenMai,              // null neu khong ap ma / ma loi
        String loiKhuyenMai,              // ly do ma khong ap duoc (hien cho khach), null neu OK
        BigDecimal tienGiam,
        Map<Long, BigDecimal> phanBoGiam, // phienBanId -> phan voucher cua dong do
        BigDecimal phiVanChuyen,
        BigDecimal tongThanhToan
) {
    public int tongSoLuong() {
        return dongs.stream().mapToInt(DongGioHang::soLuong).sum();
    }

    /** Tiet kiem = giam gia phien ban + voucher. */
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
