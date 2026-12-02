package fit.iuh.smartphone.entity.danhgia;

import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Đánh giá sản phẩm (bảng danh_gia). Mỗi dòng đơn (chi_tiet_don_hang) chỉ đánh giá 1 lần (UNIQUE).
 * Hiện ngay sau khi gửi; Admin có thể ẩn (hien_thi=false + ly_do_an). Tag / ẩn danh / ảnh-video nằm ở
 * MongoDB danh_gia_mo_rong (liên kết qua danhGiaId = id).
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

    /** Phi chuẩn hóa để truy vấn nhanh theo sản phẩm. */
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
