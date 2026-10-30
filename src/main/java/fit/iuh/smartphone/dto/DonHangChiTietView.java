package fit.iuh.smartphone.dto;

import fit.iuh.smartphone.entity.ChiTietDonHang;
import fit.iuh.smartphone.entity.DanhGia;
import fit.iuh.smartphone.entity.DonHang;
import fit.iuh.smartphone.entity.LichSuTrangThaiDonHang;
import fit.iuh.smartphone.entity.ThanhToan;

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
        boolean choThanhToanLai
) {
    public boolean choPhepDanhGia() {
        return don.getTrangThai().name().equals("DA_GIAO") && danhGia.size() < chiTiets.size();
    }
}
