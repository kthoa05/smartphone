package fit.iuh.smartphone.entity.sanpham;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Sản phẩm (bảng san_pham). Giá & tồn kho nằm ở phien_ban_san_pham.
 * Nội dung chi tiết (mô tả, thông số, ảnh) nằm ở MongoDB (noi_dung_id -> san_pham_noi_dung).
 */
@Entity
@Table(name = "san_pham")
@Getter
@Setter
@NoArgsConstructor
public class SanPham {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_san_pham", nullable = false, unique = true, length = 30)
    private String maSanPham;

    @Column(name = "ten_san_pham", nullable = false, length = 255)
    private String tenSanPham;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "thuong_hieu_id", nullable = false)
    private ThuongHieu thuongHieu;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "danh_muc_id", nullable = false)
    private DanhMuc danhMuc;

    @Enumerated(EnumType.STRING)
    @Column(name = "phan_loai", length = 20)
    private PhanLoaiSanPham phanLoai;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiSanPham trangThai = TrangThaiSanPham.NHAP;

    @Column(name = "diem_danh_gia_tb", nullable = false, precision = 3, scale = 2)
    private BigDecimal diemDanhGiaTb = BigDecimal.ZERO;

    @Column(name = "so_danh_gia", nullable = false)
    private int soDanhGia = 0;

    /** ObjectId của document san_pham_noi_dung bên MongoDB. */
    @Column(name = "noi_dung_id", length = 24)
    private String noiDungId;

    @Column(name = "ngay_tao", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_cap_nhat", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayCapNhat;

    @OneToMany(mappedBy = "sanPham", fetch = FetchType.LAZY)
    private List<PhienBanSanPham> phienBans = new ArrayList<>();
}
