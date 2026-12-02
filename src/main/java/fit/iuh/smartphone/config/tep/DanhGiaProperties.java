package fit.iuh.smartphone.config.tep;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

/**
 * Giới hạn đánh giá sản phẩm (app.danh-gia.* trong application.properties).
 * Giá trị mặc định ở đây = giá trị trong application.properties, để app chạy đúng cả khi file đó chưa có cấu hình.
 */
@Component
@ConfigurationProperties(prefix = "app.danh-gia")
@Getter
@Setter
public class DanhGiaProperties {

    /** Cột danh_gia.binh_luan là varchar(2000) -> không được đặt binh-luan-toi-da lớn hơn. */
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

    /** Ghi trên giao diện, vd "10MB". */
    public String anhToiDaHienThi() {
        return anhToiDa.toMegabytes() + "MB";
    }

    public String videoToiDaHienThi() {
        return videoToiDa.toMegabytes() + "MB";
    }
}
