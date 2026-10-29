package fit.iuh.smartphone.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Mot LAN thanh toan cua don (bang thanh_toan). 1 don co the nhieu lan (VNPay thu lai).
 * Phuong thuc nam o don_hang. ma_tham_chieu = vnp_TxnRef (vd DH261029001T1).
 */
@Entity
@Table(name = "thanh_toan")
@Getter
@Setter
@NoArgsConstructor
public class ThanhToan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_hang_id", nullable = false)
    private DonHang donHang;

    @Column(name = "ma_thanh_toan", nullable = false, unique = true, length = 40)
    private String maThanhToan;

    @Column(name = "ma_tham_chieu", nullable = false, unique = true, length = 60)
    private String maThamChieu;

    /** Ma giao dich ben cong VNPay (vnp_TransactionNo). */
    @Column(name = "ma_giao_dich", length = 60)
    private String maGiaoDich;

    @Column(name = "so_tien", nullable = false, precision = 15, scale = 0)
    private BigDecimal soTien;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiGiaoDich trangThai = TrangThaiGiaoDich.DANG_CHO;

    @Column(name = "so_tien_da_hoan", nullable = false, precision = 15, scale = 0)
    private BigDecimal soTienDaHoan = BigDecimal.ZERO;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_thanh_toan")
    private LocalDateTime ngayThanhToan;

    @Column(name = "ngay_hoan")
    private LocalDateTime ngayHoan;
}
