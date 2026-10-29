package fit.iuh.smartphone.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Cau hinh cong VNPay (app.vnpay.*). Dang ky sandbox tai https://sandbox.vnpayment.vn/devreg
 * de lay tmn-code + hash-secret. mock=true: dung trang gia lap cong VNPay noi bo (dev, khong can tai khoan).
 */
@Component
@ConfigurationProperties(prefix = "app.vnpay")
@Getter
@Setter
public class VnPayProperties {

    private boolean mock = true;
    private String tmnCode = "";
    private String hashSecret = "";
    private String payUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
}
