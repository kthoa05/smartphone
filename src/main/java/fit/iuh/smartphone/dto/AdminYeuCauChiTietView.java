package fit.iuh.smartphone.dto;

import fit.iuh.smartphone.entity.YeuCauDoiTra;
import fit.iuh.smartphone.entity.YeuCauHinhAnh;

import java.math.BigDecimal;
import java.util.List;

/** Du lieu chi tiet yeu cau doi/tra cho man hinh Admin. */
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
