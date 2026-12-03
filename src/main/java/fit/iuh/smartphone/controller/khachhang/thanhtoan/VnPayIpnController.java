package fit.iuh.smartphone.controller.khachhang.thanhtoan;

import fit.iuh.smartphone.service.khachhang.thanhtoan.VnPayService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * IPN: VNPay gọi server-server để báo kết quả (không có cookie đăng nhập -> permitAll, xác thực bằng chữ ký).
 * Khai báo URL này trong trang quản trị merchant VNPay. Trả JSON {RspCode, Message} theo đặc tả VNPay.
 */
@RestController
@RequiredArgsConstructor
public class VnPayIpnController {

    private static final Logger log = LoggerFactory.getLogger(VnPayIpnController.class);

    private final VnPayService vnPayService;

    /**
     * GET /thanh-toan/vnpay/ipn: server VNPay gọi thẳng server mình (không qua trình duyệt, không có cookie, nên permitAll).
     * An toàn nhờ VnPayService.xuLyKetQua kiểm chữ ký HMAC. Trả JSON {RspCode, Message} đúng chuẩn VNPay;
     * lỗi bất ngờ trả 99 để VNPay gọi lại sau. Đây là nguồn CHÍNH để ghi nhận đơn đã thanh toán.
     */
    @GetMapping("/thanh-toan/vnpay/ipn")
    public Map<String, String> ipn(@RequestParam Map<String, String> params) {
        try {
            var ketQua = vnPayService.xuLyKetQua(params);
            log.info("IPN VNPay {} -> {}", params.get("vnp_TxnRef"), ketQua.rspCode());
            return Map.of("RspCode", ketQua.rspCode(), "Message", ketQua.message());
        } catch (RuntimeException e) {
            log.error("Loi xu ly IPN VNPay {}", params.get("vnp_TxnRef"), e);
            return Map.of("RspCode", "99", "Message", "Unknown error");
        }
    }
}
