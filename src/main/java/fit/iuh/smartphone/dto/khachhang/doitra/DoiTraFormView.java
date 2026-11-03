package fit.iuh.smartphone.dto.khachhang.doitra;

import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Du lieu trang gui yeu cau doi / tra cho 1 don. */
public record DoiTraFormView(
        DonHang don,
        DieuKienDoiTra dieuKien,
        List<ChiTietDonHang> chiTiets,
        Map<Long, String> anh,                         // chiTietId -> anh san pham
        Map<Long, Integer> conLai,                     // chiTietId -> so luong con duoc yeu cau
        Map<Long, List<PhienBanSanPham>> phienBanDoi,  // chiTietId -> phien ban cung san pham con hang (de doi)
        Map<Long, BigDecimal> donGiaThucTra            // chiTietId -> gia thuc tra 1 san pham (da tru voucher)
) {
    public boolean coDongYeuCauDuoc() {
        return conLai.values().stream().anyMatch(n -> n > 0);
    }
}
