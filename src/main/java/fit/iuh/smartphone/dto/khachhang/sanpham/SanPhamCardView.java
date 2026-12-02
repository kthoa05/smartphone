package fit.iuh.smartphone.dto.khachhang.sanpham;

import java.math.BigDecimal;

/**
 * Dữ liệu 1 thẻ sản phẩm trên trang danh sách (gộp từ MariaDB + MongoDB).
 * Record chỉ dùng cho view Thymeleaf.
 */
public record SanPhamCardView(
        Long id,
        String maSanPham,
        String tenSanPham,
        String tenThuongHieu,
        String tenDanhMuc,
        String phanLoai,
        BigDecimal giaMin,      // giá niêm yết thấp nhất
        BigDecimal giaBanMin,   // giá bán thực tế thấp nhất (đã tính gia_giam)
        BigDecimal diemDanhGiaTb,
        int soDanhGia,
        String anhDaiDien,      // URL ảnh (Mongo), có thể null
        long tongTon
) {
    public boolean coGiamGia() {
        return giaBanMin != null && giaMin != null && giaBanMin.compareTo(giaMin) < 0;
    }

    public boolean conHang() {
        return tongTon > 0;
    }
}
