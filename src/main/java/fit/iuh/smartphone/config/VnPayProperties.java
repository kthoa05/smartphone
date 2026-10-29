package fit.iuh.smartphone.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Cau hinh cong VNPay (app.vnpay.*). Dang ky sandbox tai https://sandbox.vnpayment.vn/devreg
 * de lay tmn-code + hash-secret. mock=true: dung trang gia lap cong VNPay noi bo (dev, khong can tai khoan).
 * KHONG commit hash-secret that: dat qua bien moi truong APP_VNPAY_HASH_SECRET.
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

    @PostConstruct
    void kiemTra() {
        if (hashSecret == null || hashSecret.isBlank()) {
            if (!mock) {
                throw new IllegalStateException("Thieu app.vnpay.hash-secret khi app.vnpay.mock=false");
            }
            // Cong gia lap ky va kiem chu ky trong cung tien trinh -> dung khoa ngau nhien moi lan chay
            var khoa = new byte[32];
            new SecureRandom().nextBytes(khoa);
            hashSecret = HexFormat.of().formatHex(khoa);
        }
    }
}
