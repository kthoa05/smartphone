package fit.iuh.smartphone.repository.sanpham;

import java.math.BigDecimal;

/** Kết quả tính giá cơ bản (min) theo từng sản phẩm cho trang danh sách. */
public interface GiaCoBanProjection {
    Long getSanPhamId();

    /** Giá niêm yết thấp nhất trong các phiên bản đang bán. */
    BigDecimal getGiaMin();

    /** Giá bán thực tế thấp nhất (đã tính gia_giam). */
    BigDecimal getGiaBanMin();

    /** Tổng tồn kho của sản phẩm. */
    Long getTongTon();
}
