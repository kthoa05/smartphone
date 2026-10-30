package fit.iuh.smartphone.dto;

import fit.iuh.smartphone.entity.ChiTietDonHang;
import fit.iuh.smartphone.entity.DonHang;

import java.util.List;
import java.util.Map;

/** 1 the don tren trang lich su don hang. */
public record DonHangTomTat(
        DonHang don,
        List<ChiTietDonHang> chiTiets,
        Map<Long, String> anh,     // chiTietId -> url anh (Mongo)
        int soChuaDanhGia,         // dong chua danh gia (chi tinh khi don DA_GIAO)
        boolean choPhepHuy,
        boolean choThanhToanLai
) {
    public int tongSoLuong() {
        return chiTiets.stream().mapToInt(ChiTietDonHang::getSoLuong).sum();
    }
}
