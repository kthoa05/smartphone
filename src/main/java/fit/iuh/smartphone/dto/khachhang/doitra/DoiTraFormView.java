package fit.iuh.smartphone.dto.khachhang.doitra;

import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Dữ liệu trang gửi yêu cầu đổi / trả cho 1 đơn. */
public record DoiTraFormView(
        DonHang don,
        DieuKienDoiTra dieuKien,
        List<ChiTietDonHang> chiTiets,
        Map<Long, String> anh,                         // chiTietId -> ảnh sản phẩm
        Map<Long, Integer> conLai,                     // chiTietId -> số lượng còn được yêu cầu
        Map<Long, List<PhienBanSanPham>> phienBanDoi,  // chiTietId -> phiên bản cùng sản phẩm còn hàng (để đổi)
        Map<Long, BigDecimal> donGiaThucTra            // chiTietId -> giá thực trả 1 sản phẩm (đã trừ voucher)
) {
    public boolean coDongYeuCauDuoc() {
        return conLai.values().stream().anyMatch(n -> n > 0);
    }
}
