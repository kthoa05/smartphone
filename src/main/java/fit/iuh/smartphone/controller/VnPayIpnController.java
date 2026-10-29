package fit.iuh.smartphone.controller;

import fit.iuh.smartphone.service.VnPayService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * IPN: VNPay goi server-server de bao ket qua (khong co cookie dang nhap -> permitAll, xac thuc bang chu ky).
 * Cau hinh URL nay trong trang quan tri merchant VNPay. Tra JSON {RspCode, Message} theo dac ta VNPay.
 */
@RestController
@RequiredArgsConstructor
public class VnPayIpnController {

    private final VnPayService vnPayService;

    @GetMapping("/thanh-toan/vnpay/ipn")
    public Map<String, String> ipn(@RequestParam Map<String, String> params) {
        try {
            var ketQua = vnPayService.xuLyKetQua(params);
            return Map.of("RspCode", ketQua.rspCode(), "Message", ketQua.message());
        } catch (RuntimeException e) {
            return Map.of("RspCode", "99", "Message", "Unknown error");
        }
    }
}
