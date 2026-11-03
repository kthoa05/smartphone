package fit.iuh.smartphone.dto.khachhang.sanpham;

import java.math.BigDecimal;

/**
 * Du lieu 1 the san pham tren trang danh sach (gop tu MariaDB + MongoDB).
 * Record view-only cho Thymeleaf.
 */
public record SanPhamCardView(
        Long id,
        String maSanPham,
        String tenSanPham,
        String tenThuongHieu,
        String tenDanhMuc,
        String phanLoai,
        BigDecimal giaMin,      // gia niem yet thap nhat
        BigDecimal giaBanMin,   // gia ban thuc te thap nhat (da tinh gia_giam)
        BigDecimal diemDanhGiaTb,
        int soDanhGia,
        String anhDaiDien,      // URL anh (Mongo), co the null
        long tongTon
) {
    public boolean coGiamGia() {
        return giaBanMin != null && giaMin != null && giaBanMin.compareTo(giaMin) < 0;
    }

    public boolean conHang() {
        return tongTon > 0;
    }
}
