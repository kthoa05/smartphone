package fit.iuh.smartphone.dto.khachhang.taikhoan;

import fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang;
import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import java.math.BigDecimal;

/** Dữ liệu trang hồ sơ: khách + địa chỉ mặc định + tiến độ lên hạng (tính từ tổng chi tiêu 12 tháng). */
public record HoSoView(
        KhachHang khach,
        DiaChiGiaoHang diaChiMacDinh,  // có thể null
        HangThanhVien hangTiepTheo,    // null = đã ở hạng cao nhất
        int phanTramLenHang,
        BigDecimal conThieu,           // số tiền còn thiếu để lên hạng tiếp theo
        long soDonHang
) {
}
