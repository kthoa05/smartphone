package fit.iuh.smartphone.dto.khachhang.taikhoan;

import fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang;
import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import java.math.BigDecimal;

/** Du lieu trang ho so: khach + dia chi mac dinh + tien do len hang (tinh tu tong chi tieu 12 thang). */
public record HoSoView(
        KhachHang khach,
        DiaChiGiaoHang diaChiMacDinh,  // co the null
        HangThanhVien hangTiepTheo,    // null = da o hang cao nhat
        int phanTramLenHang,
        BigDecimal conThieu,           // so tien con thieu de len hang tiep theo
        long soDonHang
) {
}
