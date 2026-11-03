package fit.iuh.smartphone.dto.khachhang.doitra;

import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.doitra.YeuCauHinhAnh;
import java.math.BigDecimal;
import java.util.List;

/** Trang theo doi 1 yeu cau doi / tra. */
public record YeuCauChiTietView(
        YeuCauDoiTra yc,
        List<YeuCauHinhAnh> media,
        String anhSanPham,
        BigDecimal soTienHoanDuKien   // tra hang: gia da mua sau khi tru phan voucher (dac ta 2.3.5)
) {
    public long soAnh() {
        return media.stream().filter(m -> !m.laVideo()).count();
    }

    public long soVideo() {
        return media.stream().filter(YeuCauHinhAnh::laVideo).count();
    }
}
