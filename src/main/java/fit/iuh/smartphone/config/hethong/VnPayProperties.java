package fit.iuh.smartphone.config.hethong;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Cấu hình cổng VNPay (app.vnpay.*), đọc từ .env: VNPAY_MOCK, VNPAY_TMN_CODE, VNPAY_HASH_SECRET.
 * Đăng ký sandbox tại https://sandbox.vnpayment.vn/devreg để lấy tmn-code + hash-secret.
 * mock=true: dùng trang giả lập cổng VNPay nội bộ (không cần tài khoản). KHÔNG commit hash-secret thật.
 */
@Component
@ConfigurationProperties(prefix = "app.vnpay")
@Getter
@Setter
public class VnPayProperties {

    private boolean mock = true;
    private String tmnCode = "";
    private String hashSecret = "";
    private String payUrl = "https://sandbox.vnpaytest.vn/paymentv2/vpcpay.html";

    @PostConstruct
    void kiemTra() {
        if (hashSecret == null || hashSecret.isBlank()) {
            if (!mock) {
                throw new IllegalStateException("Thieu VNPAY_HASH_SECRET khi VNPAY_MOCK=false (xem docs/third/vnpay-dang-ky-sandbox.md)");
            }
            // Cổng giả lập ký và kiểm chữ ký trong cùng tiến trình -> dùng khóa ngẫu nhiên mỗi lần chạy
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
