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

/** Trang chi tiết 1 đơn của khách. */
public record DonHangChiTietView(
        DonHang don,
        List<ChiTietDonHang> chiTiets,
        Map<Long, String> anh,               // chiTietId -> url ảnh
        Map<Long, DanhGia> danhGia,          // chiTietId -> đánh giá đã gửi
        List<LichSuTrangThaiDonHang> lichSu, // dòng thời gian trạng thái
        ThanhToan thanhToan,                 // lần thanh toán gần nhất (có thể null)
        boolean choPhepHuy,
        DieuKienDoiTra dieuKien,
        Map<Long, List<YeuCauDoiTra>> yeuCau  // chiTietId -> yêu cầu đổi / trả (mới nhất trước)
) {
    /** Còn hạn và còn dòng chưa bị yêu cầu hết số lượng (không tính yêu cầu bị từ chối). */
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
