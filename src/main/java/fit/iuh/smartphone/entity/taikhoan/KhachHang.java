package fit.iuh.smartphone.entity.taikhoan;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Hồ sơ khách hàng (bảng khach_hang). PK đồng thời là FK trỏ về tai_khoan.id (shared PK).
 * Giỏ hàng KHÔNG lưu ở đây (lưu ở Redis/Session).
 */
@Entity
@Table(name = "khach_hang")
@Getter
@Setter
@NoArgsConstructor
public class KhachHang {

    /** = tai_khoan.id (shared primary key). */
    @Id
    @Column(name = "tai_khoan_id")
    private Long taiKhoanId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tai_khoan_id")
    private TaiKhoan taiKhoan;

    @Column(name = "ma_khach_hang", nullable = false, unique = true, length = 30)
    private String maKhachHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hang_id", nullable = false)
    private HangThanhVien hang;

    @Column(name = "tong_tien_12_thang", nullable = false, precision = 15, scale = 0)
    private BigDecimal tongTien12Thang = BigDecimal.ZERO;

    @Column(name = "ngay_tinh_hang")
    private LocalDateTime ngayTinhHang;

    @Column(name = "la_sinh_vien", nullable = false)
    private boolean laSinhVien = false;

    @Column(name = "email_sinh_vien", length = 150)
    private String emailSinhVien;

    @Column(name = "ngay_xac_minh_sinh_vien")
    private LocalDateTime ngayXacMinhSinhVien;

    @Column(name = "nguoi_xac_minh_id")
    private Long nguoiXacMinhId;
}
