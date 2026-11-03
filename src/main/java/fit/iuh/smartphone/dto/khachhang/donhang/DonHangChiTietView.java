package fit.iuh.smartphone.dto.khachhang.donhang;

import fit.iuh.smartphone.dto.khachhang.doitra.DieuKienDoiTra;
import fit.iuh.smartphone.entity.danhgia.DanhGia;
import fit.iuh.smartphone.entity.doitra.TrangThaiYeuCau;
import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.LichSuTrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.ThanhToan;
import java.util.List;
import java.util.Map;

/** Trang chi tiet 1 don cua khach. */
public record DonHangChiTietView(
        DonHang don,
        List<ChiTietDonHang> chiTiets,
        Map<Long, String> anh,               // chiTietId -> url anh
        Map<Long, DanhGia> danhGia,          // chiTietId -> danh gia da gui
        List<LichSuTrangThaiDonHang> lichSu, // dong thoi gian trang thai
        ThanhToan thanhToan,                 // lan thanh toan gan nhat (co the null)
        boolean choPhepHuy,
        DieuKienDoiTra dieuKien,
        Map<Long, List<YeuCauDoiTra>> yeuCau  // chiTietId -> yeu cau doi / tra (moi nhat truoc)
) {
    /** Con han va con dong chua bi yeu cau het so luong (khong tinh yeu cau bi tu choi). */
    public boolean choPhepDoiTra() {
        if (!dieuKien.conHan()) {
            return false;
        }
        return chiTiets.stream().anyMatch(ct -> yeuCau.getOrDefault(ct.getId(), List.of()).stream()
                .filter(y -> y.getTrangThai() != TrangThaiYeuCau.TU_CHOI)
                .mapToInt(YeuCauDoiTra::getSoLuong).sum() < ct.getSoLuong());
    }

    public boolean choPhepDanhGia() {
        return don.getTrangThai().name().equals("DA_GIAO") && danhGia.size() < chiTiets.size();
    }
}
