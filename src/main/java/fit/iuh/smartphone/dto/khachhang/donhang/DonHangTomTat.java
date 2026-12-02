package fit.iuh.smartphone.dto.khachhang.donhang;

import fit.iuh.smartphone.dto.khachhang.doitra.DieuKienDoiTra;
import fit.iuh.smartphone.entity.doitra.TrangThaiYeuCau;
import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import java.util.List;
import java.util.Map;

/** 1 thẻ đơn trên trang lịch sử đơn hàng. */
public record DonHangTomTat(
        DonHang don,
        List<ChiTietDonHang> chiTiets,
        Map<Long, String> anh,     // chiTietId -> url ảnh (Mongo)
        int soChuaDanhGia,         // dòng chưa đánh giá (chỉ tính khi đơn DA_GIAO)
        boolean choPhepHuy,
        DieuKienDoiTra dieuKien,
        List<YeuCauDoiTra> yeuCaus  // yêu cầu đổi / trả của đơn (mới nhất trước)
) {
    /** Còn dòng chưa bị yêu cầu hết số lượng + còn hạn -> hiện nút yêu cầu đổi / trả. */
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
