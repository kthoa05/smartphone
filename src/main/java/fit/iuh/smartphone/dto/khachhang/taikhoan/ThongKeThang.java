package fit.iuh.smartphone.dto.khachhang.taikhoan;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** So lieu 1 thang tren trang Thong ke ca nhan. Cac field duoc dua sang JS de ve bieu do. */
public record ThongKeThang(
        String thang,      // vd "10/2026"
        String nhanTruc,   // vd "10/26"
        int soDon,         // don giao thanh cong trong thang
        BigDecimal tien,   // tong_thanh_toan - tong_tien_hoan cua cac don do
        int soHuy          // don dat trong thang va da huy
) {
    /** Gia tri trung binh moi don thanh cong trong thang; 0 neu thang khong co don. */
    public BigDecimal giaTriTrungBinh() {
        return soDon == 0 ? BigDecimal.ZERO : tien.divide(BigDecimal.valueOf(soDon), 0, RoundingMode.HALF_UP);
    }
}