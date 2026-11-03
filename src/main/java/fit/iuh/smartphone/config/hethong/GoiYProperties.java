package fit.iuh.smartphone.config.hethong;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * So luong goi y san pham (app.goi-y.* trong application.properties).
 * Gia tri mac dinh o day = gia tri trong application.properties, de app chay dung ca khi file do chua co cau hinh.
 */
@Component
@ConfigurationProperties(prefix = "app.goi-y")
@Getter
@Setter
public class GoiYProperties {

    /** Luoi goi y xep 4 cot tren may tinh, nen chon boi so cua 4 de hang khong bi le. */
    private int soTrangChu = 8;
    private int soTuongTu = 4;
    /** Khoi "San pham ban chay" tinh tren don trong bao nhieu ngay gan nhat. */
    private int soNgayBanChay = 90;

    @PostConstruct
    void kiemTra() {
        if (soTrangChu < 1 || soTuongTu < 1 || soNgayBanChay < 1) {
            throw new IllegalStateException("Cau hinh app.goi-y.* khong hop le");
        }
    }
}
