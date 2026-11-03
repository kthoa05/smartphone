package fit.iuh.smartphone.entity.danhgia;

import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Danh gia san pham (bang danh_gia). Moi dong don (chi_tiet_don_hang) chi danh gia 1 lan (UNIQUE).
 * Hien ngay sau khi gui; Admin co the an (hien_thi=false + ly_do_an). Tag / an danh / anh-video nam o
 * MongoDB danh_gia_mo_rong (lien ket qua danhGiaId = id).
 */
@Entity
@Table(name = "danh_gia")
@Getter
@Setter
@NoArgsConstructor
public class DanhGia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chi_tiet_don_hang_id", nullable = false, unique = true)
    private Long chiTietDonHangId;
    @Column(name = "khach_hang_id", nullable = false)
    private Long khachHangId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khach_hang_id", insertable = false, updatable = false)
    private KhachHang khachHang;

    /** Denormalize de truy van nhanh theo san pham. */
    @Column(name = "san_pham_id", nullable = false)
    private Long sanPhamId;

    @Column(name = "so_sao", nullable = false)
    private int soSao;

    @Column(name = "binh_luan", length = 2000)
    private String binhLuan;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;

    @Column(name = "hien_thi", nullable = false)
    private boolean hienThi = true;

    @Column(name = "ly_do_an", length = 500)
    private String lyDoAn;

    @Column(name = "admin_an_id")
    private Long adminAnId;

    @Column(name = "ngay_an")
    private LocalDateTime ngayAn;
    public void setKhachHang(KhachHang kh) {
        this.khachHang = kh;
        this.khachHangId = (kh == null) ? null : kh.getTaiKhoanId();
    }

}
