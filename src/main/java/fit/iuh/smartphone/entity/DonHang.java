package fit.iuh.smartphone.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "don_hang")
@Getter
@Setter
@NoArgsConstructor
public class DonHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "ma_don_hang", nullable = false, unique = true, length = 20)
    private String maDonHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khach_hang_id", nullable = false)
    private KhachHang khachHang;

    @Column(name = "dia_chi_giao_hang_id")
    private Long diaChiGiaoHangId;

    @Column(name = "cua_hang_id")
    private Integer cuaHangId;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiDonHang trangThai = TrangThaiDonHang.CHO_XAC_NHAN;

    @Enumerated(EnumType.STRING)
    @Column(name = "hinh_thuc_nhan", nullable = false, length = 20)
    private HinhThucNhanHang hinhThucNhan;

    @Column(name = "tong_tien", nullable = false, precision = 15, scale = 0)
    private BigDecimal tongTien;

    @Column(name = "tien_ship", precision = 15, scale = 0)
    private BigDecimal tienShip = BigDecimal.ZERO;

    @Column(name = "tong_sau_ship", precision = 15, scale = 0)
    private BigDecimal tongSauShip;

    @Column(name = "tien_giam_gia", precision = 15, scale = 0)
    private BigDecimal tienGiamGia = BigDecimal.ZERO;

    @Column(name = "ghi_chu", columnDefinition = "TEXT")
    private String ghiChu;

    @Column(name = "ma_so_thue", length = 20)
    private String maSoThue;

    @Column(name = "ten_cong_ty", length = 255)
    private String tenCongTy;

    @Column(name = "dia_chi_cong_ty", columnDefinition = "TEXT")
    private String diaChiCongTy;

    @Column(name = "ten_nguoi_nhan", length = 255)
    private String tenNguoiNhan;

    @Column(name = "so_dien_thoai_nguoi_nhan", length = 20)
    private String soDienThoaiNguoiNhan;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_cap_nhat")
    private LocalDateTime ngayCapNhat;

    @OneToMany(mappedBy = "donHang", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ChiTietDonHang> chiTiet;

    @OneToOne(mappedBy = "donHang", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private ThanhToan thanhToan;

    @PrePersist
    protected void onCreate() {
        ngayTao = LocalDateTime.now();
        ngayCapNhat = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        ngayCapNhat = LocalDateTime.now();
    }
}
