package fit.iuh.smartphone.repository.sanpham;

import java.math.BigDecimal;

/** Ket qua tinh gia co ban (min) theo tung san pham cho trang danh sach. */
public interface GiaCoBanProjection {
    Long getSanPhamId();

    /** Gia niem yet thap nhat trong cac phien ban dang ban. */
    BigDecimal getGiaMin();

    /** Gia ban thuc te thap nhat (da tinh gia_giam). */
    BigDecimal getGiaBanMin();

    /** Tong ton kho cua san pham. */
    Long getTongTon();
}
