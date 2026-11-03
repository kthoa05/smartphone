package fit.iuh.smartphone.config.tep;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

/**
 * Gioi han danh gia san pham (app.danh-gia.* trong application.properties).
 * Gia tri mac dinh o day = gia tri trong application.properties, de app chay dung ca khi file do chua co cau hinh.
 */
@Component
@ConfigurationProperties(prefix = "app.danh-gia")
@Getter
@Setter
public class DanhGiaProperties {

    /** Cot danh_gia.binh_luan la varchar(2000) -> khong duoc dat binh-luan-toi-da lon hon. */
    private static final int COT_BINH_LUAN = 2000;

    private int binhLuanToiThieu = 20;
    private int binhLuanToiDa = 2000;
    private int soAnhToiDa = 5;
    private int soVideoToiDa = 1;
    private DataSize anhToiDa = DataSize.ofMegabytes(10);
    private DataSize videoToiDa = DataSize.ofMegabytes(20);

    @PostConstruct
    void kiemTra() {
        if (binhLuanToiThieu < 0 || binhLuanToiDa > COT_BINH_LUAN || binhLuanToiThieu > binhLuanToiDa) {
            throw new IllegalStateException("app.danh-gia.binh-luan-toi-thieu/toi-da khong hop le (toi da " + COT_BINH_LUAN + ")");
        }
    }

    /** Ghi tren giao dien, vd "10MB". */
    public String anhToiDaHienThi() {
        return anhToiDa.toMegabytes() + "MB";
    }

    public String videoToiDaHienThi() {
        return videoToiDa.toMegabytes() + "MB";
    }
}
