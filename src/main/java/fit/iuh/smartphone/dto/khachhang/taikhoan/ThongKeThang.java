package fit.iuh.smartphone.dto.khachhang.taikhoan;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Số liệu 1 tháng trên trang Thống kê cá nhân. Các field được đưa sang JS để vẽ biểu đồ. */
public record ThongKeThang(
        String thang,      // vd "10/2026"
        String nhanTruc,   // vd "10/26"
        int soDon,         // đơn giao thành công trong tháng
        BigDecimal tien,   // tong_thanh_toan - tong_tien_hoan của các đơn đó
        int soHuy          // đơn đặt trong tháng và đã hủy
) {
    /** Giá trị trung bình mỗi đơn thành công trong tháng; 0 nếu tháng không có đơn. */
    public BigDecimal giaTriTrungBinh() {
        return soDon == 0 ? BigDecimal.ZERO : tien.divide(BigDecimal.valueOf(soDon), 0, RoundingMode.HALF_UP);
    }
}