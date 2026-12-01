package fit.iuh.smartphone.config.hethong;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Cau hinh cong VNPay (app.vnpay.*), doc tu .env: VNPAY_MOCK, VNPAY_TMN_CODE, VNPAY_HASH_SECRET.
 * Dang ky sandbox tai https://sandbox.vnpayment.vn/devreg de lay tmn-code + hash-secret.
 * mock=true: dung trang gia lap cong VNPay noi bo (khong can tai khoan). KHONG commit hash-secret that.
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
                throw new IllegalStateException("Thieu VNPAY_HASH_SECRET khi VNPAY_MOCK=false (xem docs/third/vnpay-dang-ky-sandbox.md)");
            }
            // Cong gia lap ky va kiem chu ky trong cung tien trinh -> dung khoa ngau nhien moi lan chay
            var khoa = new byte[32];
            new SecureRandom().nextBytes(khoa);
            hashSecret = HexFormat.of().formatHex(khoa);
        }
        if (!mock && (tmnCode == null || tmnCode.isBlank())) {
            throw new IllegalStateException("Thieu VNPAY_TMN_CODE khi VNPAY_MOCK=false");
        }
        hashSecret = hashSecret.trim();
        tmnCode = tmnCode == null ? "" : tmnCode.trim();
    }
}
