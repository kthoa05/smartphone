package fit.iuh.smartphone.dto.khachhang.doitra;

import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.doitra.YeuCauHinhAnh;
import java.math.BigDecimal;
import java.util.List;

/** Trang theo dõi 1 yêu cầu đổi / trả. */
public record YeuCauChiTietView(
        YeuCauDoiTra yc,
        List<YeuCauHinhAnh> media,
        String anhSanPham,
        BigDecimal soTienHoanDuKien   // trả hàng: giá đã mua sau khi trừ phần voucher (đặc tả 2.3.5)
) {
    public long soAnh() {
        return media.stream().filter(m -> !m.laVideo()).count();
    }

    public long soVideo() {
        return media.stream().filter(YeuCauHinhAnh::laVideo).count();
    }
}
