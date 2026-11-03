package fit.iuh.smartphone.entity.atpay;

import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.donhang.DonHang;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Mot dong so giao dich AT Pay (bang giao_dich_at_pay). Chi them moi, khong sua / xoa. */
@Entity
@Table(name = "giao_dich_at_pay")
@Getter
@Setter
@NoArgsConstructor
public class GiaoDichAtPay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "khach_hang_id", nullable = false)
    private Long khachHangId;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai", nullable = false, length = 20)
    private LoaiGiaoDichAtPay loai;

    /** Luon > 0. */
    @Column(name = "so_tien", nullable = false, precision = 15, scale = 0)
    private BigDecimal soTien;

    @Column(name = "so_du_sau", nullable = false, precision = 15, scale = 0)
    private BigDecimal soDuSau;

    /** CONG_TU_TRA_HANG: yeu cau tra hang sinh ra khoan tien. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "yeu_cau_doi_tra_id")
    private YeuCauDoiTra yeuCauDoiTra;

    /** TRU_VAO_DON_HANG / HOAN_TU_HUY_DON: don hang lien quan. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_hang_id")
    private DonHang donHang;

    @Column(name = "ghi_chu", length = 255)
    private String ghiChu;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;

    /** Tien vao: +so_tien ; tien ra: -so_tien (dung de hien dau + / -). */
    public BigDecimal soTienCoDau() {
        return loai.isTienVao() ? soTien : soTien.negate();
    }
}
