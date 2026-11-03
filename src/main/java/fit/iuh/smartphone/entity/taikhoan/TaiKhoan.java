package fit.iuh.smartphone.entity.taikhoan;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Tai khoan dang nhap (bang tai_khoan). Mot tai khoan la CUSTOMER hoac ADMIN.
 * Dem dang nhap sai / khoa 15 phut nam o Redis; khoa do Admin (BI_KHOA) nam o day.
 */
@Entity
@Table(name = "tai_khoan")
@Getter
@Setter
@NoArgsConstructor
public class TaiKhoan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "so_dien_thoai", nullable = false, unique = true, length = 20)
    private String soDienThoai;

    /** Hash BCrypt. Khong bao gio xuat ra ngoai. */
    @Column(name = "mat_khau_hash", nullable = false, length = 255)
    private String matKhauHash;

    @Column(name = "ho_ten", nullable = false, length = 150)
    private String hoTen;

    @Enumerated(EnumType.STRING)
    @Column(name = "vai_tro", nullable = false, length = 20)
    private VaiTro vaiTro;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiTaiKhoan trangThai = TrangThaiTaiKhoan.HOAT_DONG;

    /** Chi dang nhap duoc sau khi bam link kich hoat trong email. */
    @Column(name = "da_kich_hoat", nullable = false)
    private boolean daKichHoat = false;

    @Column(name = "ly_do_khoa", length = 500)
    private String lyDoKhoa;

    @Column(name = "ngay_khoa")
    private LocalDateTime ngayKhoa;

    @Column(name = "nguoi_khoa_id")
    private Long nguoiKhoaId;

    @Column(name = "ngay_tao", nullable = false, updatable = false, insertable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_cap_nhat", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayCapNhat;

    public boolean isAdmin() {
        return vaiTro == VaiTro.ADMIN;
    }

    public boolean isBiKhoa() {
        return trangThai == TrangThaiTaiKhoan.BI_KHOA;
    }

    /** Dang nhap duoc khi da kich hoat va chua bi Admin khoa. */
    public boolean isDangNhapDuoc() {
        return daKichHoat && trangThai == TrangThaiTaiKhoan.HOAT_DONG;
    }
}
