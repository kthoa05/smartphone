package fit.iuh.smartphone.entity.donhang;

import fit.iuh.smartphone.entity.khuyenmai.KhuyenMai;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Đơn hàng (bảng don_hang). Địa chỉ giao là SNAPSHOT lúc đặt (không FK sang sổ địa chỉ).
 * tong_thanh_toan = tong_tien_hang - tien_giam + phi_van_chuyen.
 */
@Entity
@Table(name = "don_hang")
@Getter
@Setter
@NoArgsConstructor
public class DonHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_don_hang", nullable = false, unique = true, length = 30)
    private String maDonHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khach_hang_id", nullable = false)
    private KhachHang khachHang;

    /** Tối đa 1 mã / đơn. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khuyen_mai_id")
    private KhuyenMai khuyenMai;

    @Enumerated(EnumType.STRING)
    @Column(name = "nguon_dat", nullable = false, length = 10)
    private NguonDat nguonDat = NguonDat.WEB;

    @Column(name = "ngay_lap", nullable = false)
    private LocalDateTime ngayLap;

    @Column(name = "ten_nguoi_nhan", nullable = false, length = 150)
    private String tenNguoiNhan;

    @Column(name = "so_dien_thoai_nhan", nullable = false, length = 20)
    private String soDienThoaiNhan;

    @Column(name = "dia_chi_giao", nullable = false, length = 500)
    private String diaChiGiao;

    @Column(name = "ghi_chu", length = 500)
    private String ghiChu;

    @Enumerated(EnumType.STRING)
    @Column(name = "phuong_thuc_thanh_toan", nullable = false, length = 10)
    private PhuongThucThanhToan phuongThucThanhToan;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiDonHang trangThai = TrangThaiDonHang.CHO_XAC_NHAN;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_thanh_toan", nullable = false, length = 20)
    private TrangThaiThanhToan trangThaiThanhToan = TrangThaiThanhToan.CHUA_THANH_TOAN;

    @Column(name = "tong_tien_hang", nullable = false, precision = 15, scale = 0)
    private BigDecimal tongTienHang;

    @Column(name = "tien_giam", nullable = false, precision = 15, scale = 0)
    private BigDecimal tienGiam = BigDecimal.ZERO;

    @Column(name = "phi_van_chuyen", nullable = false, precision = 15, scale = 0)
    private BigDecimal phiVanChuyen = BigDecimal.ZERO;

    @Column(name = "tong_thanh_toan", nullable = false, precision = 15, scale = 0)
    private BigDecimal tongThanhToan;

    /** Phần AT Pay đã trừ vào tong_thanh_toan lúc đặt; khách chỉ trả phần còn lại. */
    @Column(name = "tien_at_pay", nullable = false, precision = 15, scale = 0)
    private BigDecimal tienAtPay = BigDecimal.ZERO;

    /** Trừ vào doanh thu và tổng chi tiêu 12 tháng. */
    @Column(name = "tong_tien_hoan", nullable = false, precision = 15, scale = 0)
    private BigDecimal tongTienHoan = BigDecimal.ZERO;

    /** Ngày giao thành công = mốc 7 ngày đổi/trả. */
    @Column(name = "ngay_giao")
    private LocalDateTime ngayGiao;

    @Column(name = "ly_do_huy", length = 500)
    private String lyDoHuy;

    @Column(name = "nguoi_huy_id")
    private Long nguoiHuyId;

    @Column(name = "ngay_huy")
    private LocalDateTime ngayHuy;

    /** VNPAY: ngay_lap + 15 phút; quá hạn chưa thanh toán -> tự hủy + hoàn tồn. COD: null. */
    @Column(name = "han_thanh_toan")
    private LocalDateTime hanThanhToan;

    @OneToMany(mappedBy = "donHang", cascade = CascadeType.ALL)
    @OrderBy("id ASC")
    private List<ChiTietDonHang> chiTiets = new ArrayList<>();

    /** Số tiền khách còn phải trả khi nhận hàng (COD) = tổng thanh toán - AT Pay. */
    public BigDecimal getTienCanThu() {
        return tongThanhToan.subtract(tienAtPay == null ? BigDecimal.ZERO : tienAtPay).max(BigDecimal.ZERO);
    }

    /** Đơn VNPay chưa thanh toán, chưa hủy, còn trong hạn 15 phút -> cho phép thanh toán (lại). */
    public boolean choPhepThanhToanVnPay(LocalDateTime now) {
        return phuongThucThanhToan == PhuongThucThanhToan.VNPAY
                && trangThai == TrangThaiDonHang.CHO_XAC_NHAN
                && trangThaiThanhToan == TrangThaiThanhToan.CHUA_THANH_TOAN
                && hanThanhToan != null && now.isBefore(hanThanhToan);
    }

    public void themChiTiet(ChiTietDonHang ct) {
        ct.setDonHang(this);
        chiTiets.add(ct);
    }
}
