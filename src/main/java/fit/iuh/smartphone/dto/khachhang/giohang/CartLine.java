package fit.iuh.smartphone.dto.khachhang.giohang;

import java.math.BigDecimal;

/** Một dòng trong giỏ hàng (đã đọc lại giá + tồn từ MariaDB, ảnh từ MongoDB). */
public record CartLine(
        Long phienBanId,
        Long sanPhamId,
        String tenSanPham,
        String tenThuongHieu,
        String moTaPhienBan,
        String anh,
        BigDecimal gia,        // giá niêm yết
        BigDecimal giaBan,     // giá bán thực tế (đã tính gia_giam)
        int soLuong,
        int tonKho
) {
    public static final int MAX_MOI_DONG = 10;

    public BigDecimal thanhTien() {
        return giaBan.multiply(BigDecimal.valueOf(soLuong));
    }

    public BigDecimal thanhTienNiemYet() {
        return gia.multiply(BigDecimal.valueOf(soLuong));
    }

    public boolean coGiamGia() {
        return giaBan.compareTo(gia) < 0;
    }

    public int toiDaMua() {
        return Math.min(MAX_MOI_DONG, tonKho);
    }

    public boolean khongDuTon() {
        return soLuong > tonKho;
    }

    public boolean sapHet() {
        return tonKho > 0 && tonKho <= 5;
    }

    public boolean datToiDa() {
        return soLuong >= toiDaMua();
    }
}