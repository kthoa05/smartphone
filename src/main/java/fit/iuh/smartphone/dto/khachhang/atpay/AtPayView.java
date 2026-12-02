package fit.iuh.smartphone.dto.khachhang.atpay;

import fit.iuh.smartphone.entity.atpay.GiaoDichAtPay;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;

/**
 * Dữ liệu trang AT Pay. Tổng đã nhận / đã dùng / số giao dịch tính trên TOÀN BỘ lịch sử (không phụ thuộc bộ lọc);
 * giaoDichs là trang đã lọc.
 */
public record AtPayView(
        BigDecimal soDu,
        BigDecimal tongDaNhan,   // tổng tiền cộng từ các yêu cầu trả hàng
        BigDecimal tongDaDung,   // tổng tiền đã trừ vào đơn (đã tính lại phần hoàn khi hủy đơn)
        long soGiaoDich,
        Page<GiaoDichAtPay> giaoDichs
) {
}
