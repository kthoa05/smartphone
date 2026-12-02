package fit.iuh.smartphone.config.tep;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

/**
 * Quy định đổi / trả hàng (app.doi-tra.* trong application.properties).
 * Giá trị mặc định ở đây = giá trị trong application.properties, để app chạy đúng cả khi file đó chưa có cấu hình.
 */
@Component
@ConfigurationProperties(prefix = "app.doi-tra")
@Getter
@Setter
public class DoiTraProperties {

    /** Cột yeu_cau_doi_tra.mo_ta_tinh_trang là varchar(1000). */
    private static final int COT_MO_TA = 1000;

    /** Đặc tả 2.3.5: trong vòng 7 ngày kể từ ngày nhận hàng. */
    private int soNgayDoiTra = 7;
    private int moTaToiThieu = 20;
    private int moTaToiDa = 1000;
    private int soAnhToiThieu = 1;
    private int soAnhToiDa = 5;
    /** Video mở hộp bắt buộc (theo quy trình trên màn hình). */
    private boolean batBuocVideo = true;
    private DataSize anhToiDa = DataSize.ofMegabytes(10);
    private DataSize videoToiDa = DataSize.ofMegabytes(20);

    @PostConstruct
    void kiemTra() {
        if (moTaToiThieu < 0 || moTaToiDa > COT_MO_TA || moTaToiThieu > moTaToiDa
                || soAnhToiThieu < 0 || soAnhToiThieu > soAnhToiDa || soNgayDoiTra < 1) {
            throw new IllegalStateException("Cau hinh app.doi-tra.* khong hop le");
        }
    }

    public String anhToiDaHienThi() {
        return anhToiDa.toMegabytes() + "MB";
    }

    public String videoToiDaHienThi() {
        return videoToiDa.toMegabytes() + "MB";
    }
}
