package fit.iuh.smartphone.entity.hethong;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Snapshot thong ke ngay (bang thong_ke_ngay). */
@Entity
@Table(name = "thong_ke_ngay")
@Getter
@Setter
@NoArgsConstructor
public class ThongKeNgay {

    @Id
    @Column(name = "ngay", nullable = false)
    private LocalDate ngay;

    @Column(name = "so_don_tao", nullable = false)
    private int soDonTao;

    @Column(name = "so_don_giao_thanh_cong", nullable = false)
    private int soDonGiaoThanhCong;

    @Column(name = "so_don_huy", nullable = false)
    private int soDonHuy;

    @Column(name = "doanh_thu", nullable = false, precision = 15, scale = 0)
    private BigDecimal doanhThu;

    @Column(name = "so_yeu_cau_doi", nullable = false)
    private int soYeuCauDoi;

    @Column(name = "so_yeu_cau_tra", nullable = false)
    private int soYeuCauTra;

    @Column(name = "so_khach_moi", nullable = false)
    private int soKhachMoi;
}
