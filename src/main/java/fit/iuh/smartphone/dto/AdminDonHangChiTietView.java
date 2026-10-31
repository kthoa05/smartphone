package fit.iuh.smartphone.dto;

import fit.iuh.smartphone.entity.ChiTietDonHang;
import fit.iuh.smartphone.entity.DonHang;
import fit.iuh.smartphone.entity.LichSuTrangThaiDonHang;
import fit.iuh.smartphone.entity.ThanhToan;
import fit.iuh.smartphone.entity.YeuCauDoiTra;

import java.util.List;
import java.util.Map;

/** Du lieu chi tiet don cho man hinh Admin. */
public record AdminDonHangChiTietView(
        DonHang don,
        List<ChiTietDonHang> chiTiets,
        Map<Long, String> anh,
        List<LichSuTrangThaiDonHang> lichSu,
        ThanhToan thanhToan,
        Map<Long, List<YeuCauDoiTra>> yeuCau
) {
}
