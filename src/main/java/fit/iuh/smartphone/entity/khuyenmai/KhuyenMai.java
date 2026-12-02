package fit.iuh.smartphone.entity.khuyenmai;

import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/** Mã giảm giá / voucher (bảng khuyen_mai). Tối đa 1 mã / đơn. */
@Entity
@Table(name = "khuyen_mai")
@Getter
@Setter
@NoArgsConstructor
public class KhuyenMai {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_khuyen_mai", nullable = false, unique = true, length = 50)
    private String maKhuyenMai;

    @Column(name = "ten_khuyen_mai", nullable = false, length = 200)
    private String tenKhuyenMai;

    @Column(name = "mo_ta", length = 1000)
    private String moTa;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_giam", nullable = false, length = 10)
    private LoaiGiam loaiGiam;

    /** % (PHAN_TRAM) hoặc số tiền (SO_TIEN). */
    @Column(name = "gia_tri_giam", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTriGiam;

    @Column(name = "giam_toi_da", precision = 15, scale = 0)
    private BigDecimal giamToiDa;

    @Column(name = "don_toi_thieu", nullable = false, precision = 15, scale = 0)
    private BigDecimal donToiThieu = BigDecimal.ZERO;

    @Column(name = "so_luot_toi_da", nullable = false)
    private int soLuotToiDa;

    @Column(name = "so_luot_moi_khach", nullable = false)
    private int soLuotMoiKhach = 1;

    @Column(name = "so_luot_da_dung", nullable = false)
    private int soLuotDaDung = 0;

    /** NULL = mọi hạng đều dùng được. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hang_toi_thieu_id")
    private HangThanhVien hangToiThieu;

    @Column(name = "chi_cho_sinh_vien", nullable = false)
    private boolean chiChoSinhVien = false;

    @Column(name = "chi_don_dau_tien", nullable = false)
    private boolean chiDonDauTien = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiKhuyenMai trangThai = TrangThaiKhuyenMai.DANG_CHAY;

    @Column(name = "ngay_bat_dau", nullable = false)
    private LocalDateTime ngayBatDau;

    @Column(name = "ngay_ket_thuc", nullable = false)
    private LocalDateTime ngayKetThuc;

    /** khuyen_mai_san_pham. Rỗng = áp dụng toàn bộ sản phẩm. */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "khuyen_mai_san_pham", joinColumns = @JoinColumn(name = "khuyen_mai_id"))
    @Column(name = "san_pham_id")
    private Set<Long> sanPhamIds = new HashSet<>();
}
