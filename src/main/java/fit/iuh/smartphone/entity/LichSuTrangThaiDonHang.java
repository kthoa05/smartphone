package fit.iuh.smartphone.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Moi lan doi trang thai don deu luu lai: ai, luc nao, ghi chu (bang lich_su_trang_thai_don_hang). */
@Entity
@Table(name = "lich_su_trang_thai_don_hang")
@Getter
@Setter
@NoArgsConstructor
public class LichSuTrangThaiDonHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "don_hang_id", nullable = false)
    private Long donHangId;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiDonHang trangThai;

    @Column(name = "ghi_chu", length = 500)
    private String ghiChu;

    /** NULL = he thong (vd tu dong huy don VNPay qua han). */
    @Column(name = "nguoi_cap_nhat_id")
    private Long nguoiCapNhatId;

    @Column(name = "thoi_gian", nullable = false)
    private LocalDateTime thoiGian;

    public LichSuTrangThaiDonHang(Long donHangId, TrangThaiDonHang trangThai, String ghiChu,
                                  Long nguoiCapNhatId, LocalDateTime thoiGian) {
        this.donHangId = donHangId;
        this.trangThai = trangThai;
        this.ghiChu = ghiChu;
        this.nguoiCapNhatId = nguoiCapNhatId;
        this.thoiGian = thoiGian;
    }
}
