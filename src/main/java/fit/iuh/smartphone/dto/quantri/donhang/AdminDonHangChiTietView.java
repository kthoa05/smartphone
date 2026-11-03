package fit.iuh.smartphone.dto.quantri.donhang;

import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.LichSuTrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.ThanhToan;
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
