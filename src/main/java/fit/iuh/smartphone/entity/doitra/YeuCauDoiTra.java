package fit.iuh.smartphone.entity.doitra;

import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Yêu cầu đổi / trả 1 dòng đơn đã giao, trong 7 ngày kể từ ngày nhận hàng (đặc tả 2.3.5).
 * Đổi: phien_ban_moi + chenh_lech_gia, khi hoàn tất tạo don_hang_thay_the. Trả: so_tien_hoan khi hoàn tất.
 */
@Entity
@Table(name = "yeu_cau_doi_tra")
@Getter
@Setter
@NoArgsConstructor
public class YeuCauDoiTra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_yeu_cau", nullable = false, unique = true, length = 30)
    private String maYeuCau;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai", nullable = false, length = 10)
    private LoaiYeuCau loai;

    @Column(name = "khach_hang_id", nullable = false)
    private Long khachHangId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chi_tiet_don_hang_id", nullable = false)
    private ChiTietDonHang chiTietDonHang;

    @Column(name = "so_luong", nullable = false)
    private int soLuong;

    @Column(name = "ly_do", nullable = false, length = 500)
    private String lyDo;

    @Column(name = "mo_ta_tinh_trang", length = 1000)
    private String moTaTinhTrang;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiYeuCau trangThai = TrangThaiYeuCau.CHO_DUYET;

    /** Bắt buộc khi TU_CHOI. */
    @Column(name = "ghi_chu_admin", length = 500)
    private String ghiChuAdmin;

    @Column(name = "admin_duyet_id")
    private Long adminDuyetId;

    @Column(name = "ngay_gui", nullable = false)
    private LocalDateTime ngayGui;

    @Column(name = "ngay_duyet")
    private LocalDateTime ngayDuyet;

    @Column(name = "da_nhan_lai_hang", nullable = false)
    private boolean daNhanLaiHang = false;

    @Column(name = "ngay_nhan_lai_hang")
    private LocalDateTime ngayNhanLaiHang;

    @Column(name = "ngay_hoan_tat")
    private LocalDateTime ngayHoanTat;

    /** Đổi hàng: phiên bản khách muốn đổi sang. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phien_ban_moi_id")
    private PhienBanSanPham phienBanMoi;

    /** Đổi hàng: > 0 khách trả thêm, < 0 khách được hoàn. */
    @Column(name = "chenh_lech_gia", precision = 15, scale = 0)
    private BigDecimal chenhLechGia;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_hang_thay_the_id")
    private DonHang donHangThayThe;

    @Column(name = "so_tien_hoan", precision = 15, scale = 0)
    private BigDecimal soTienHoan;

    @Column(name = "ngay_hoan_tien")
    private LocalDateTime ngayHoanTien;

    /** Bước trên thanh tiến trình 4 bước: 1 chờ duyệt, 2 đã duyệt, 3 đang xử lý (đã nhận lại hàng), 4 hoàn tất. */
    public int buocHienTai() {
        return switch (trangThai) {
            case CHO_DUYET -> 1;
            case TU_CHOI -> 2;
            case DA_DUYET -> daNhanLaiHang ? 3 : 2;
            case HOAN_TAT -> 4;
        };
    }

    public boolean dangMo() {
        return trangThai == TrangThaiYeuCau.CHO_DUYET || trangThai == TrangThaiYeuCau.DA_DUYET;
    }
}
