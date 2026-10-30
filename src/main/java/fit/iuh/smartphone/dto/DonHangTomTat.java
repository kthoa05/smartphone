package fit.iuh.smartphone.dto;

import fit.iuh.smartphone.entity.ChiTietDonHang;
import fit.iuh.smartphone.entity.DonHang;
import fit.iuh.smartphone.entity.TrangThaiYeuCau;
import fit.iuh.smartphone.entity.YeuCauDoiTra;

import java.util.List;
import java.util.Map;

/** 1 the don tren trang lich su don hang. */
public record DonHangTomTat(
        DonHang don,
        List<ChiTietDonHang> chiTiets,
        Map<Long, String> anh,     // chiTietId -> url anh (Mongo)
        int soChuaDanhGia,         // dong chua danh gia (chi tinh khi don DA_GIAO)
        boolean choPhepHuy,
        boolean choThanhToanLai,
        DieuKienDoiTra dieuKien,
        List<YeuCauDoiTra> yeuCaus  // yeu cau doi / tra cua don (moi nhat truoc)
) {
    /** Con dong chua bi yeu cau het so luong + con han -> hien nut yeu cau doi / tra. */
    public boolean choPhepDoiTra() {
        if (!dieuKien.conHan()) {
            return false;
        }
        return chiTiets.stream().anyMatch(ct -> yeuCaus.stream()
                .filter(y -> y.getChiTietDonHang().getId().equals(ct.getId()) && y.getTrangThai() != TrangThaiYeuCau.TU_CHOI)
                .mapToInt(YeuCauDoiTra::getSoLuong).sum() < ct.getSoLuong());
    }

    public int tongSoLuong() {
        return chiTiets.stream().mapToInt(ChiTietDonHang::getSoLuong).sum();
    }
}
