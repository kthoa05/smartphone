package fit.iuh.smartphone.config.hethong;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Số lượng gợi ý sản phẩm (app.goi-y.* trong application.properties).
 * Giá trị mặc định ở đây = giá trị trong application.properties, để app chạy đúng cả khi file đó chưa có cấu hình.
 */
@Component
@ConfigurationProperties(prefix = "app.goi-y")
@Getter
@Setter
public class GoiYProperties {

    /** Lưới gợi ý xếp 4 cột trên máy tính, nên chọn bội số của 4 để hàng không bị lẻ. */
    private int soTrangChu = 8;
    private int soTuongTu = 4;
    /** Khối "Sản phẩm bán chạy" tính trên đơn trong bao nhiêu ngày gần nhất. */
    private int soNgayBanChay = 90;

    @PostConstruct
    void kiemTra() {
        if (soTrangChu < 1 || soTuongTu < 1 || soNgayBanChay < 1) {
            throw new IllegalStateException("Cau hinh app.goi-y.* khong hop le");
        }
    }
}
