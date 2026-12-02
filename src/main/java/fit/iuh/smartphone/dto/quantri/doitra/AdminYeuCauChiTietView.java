package fit.iuh.smartphone.dto.quantri.doitra;

import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.doitra.YeuCauHinhAnh;
import java.math.BigDecimal;
import java.util.List;

/** Dữ liệu chi tiết yêu cầu đổi/trả cho màn hình Admin. */
public record AdminYeuCauChiTietView(
        YeuCauDoiTra yc,
        List<YeuCauHinhAnh> media,
        String anhSanPham,
        BigDecimal soTienHoanDuKien
) {
    public long soAnh() {
        return media.stream().filter(m -> !m.laVideo()).count();
    }

    public long soVideo() {
        return media.stream().filter(YeuCauHinhAnh::laVideo).count();
    }
}
