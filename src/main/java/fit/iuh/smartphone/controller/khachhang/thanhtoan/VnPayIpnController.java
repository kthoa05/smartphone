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
 * IPN: VNPay goi server-server de bao ket qua (khong co cookie dang nhap -> permitAll, xac thuc bang chu ky).
 * Khai bao URL nay trong trang quan tri merchant VNPay. Tra JSON {RspCode, Message} theo dac ta VNPay.
 */
@RestController
@RequiredArgsConstructor
public class VnPayIpnController {

    private static final Logger log = LoggerFactory.getLogger(VnPayIpnController.class);

    private final VnPayService vnPayService;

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
