package fit.iuh.smartphone.entity.donhang;

import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Dòng sản phẩm trong đơn (bảng chi_tiet_don_hang). Tên / nhãn phiên bản / đơn giá là SNAPSHOT lúc đặt:
 * đổi giá sản phẩm sau này không ảnh hưởng đơn đã đặt.
 * thanh_tien = so_luong * don_gia - giam_gia (giam_gia = phần voucher phân bổ cho dòng này).
 */
@Entity
@Table(name = "chi_tiet_don_hang")
@Getter
@Setter
@NoArgsConstructor
public class ChiTietDonHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_hang_id", nullable = false)
    private DonHang donHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phien_ban_id", nullable = false)
    private PhienBanSanPham phienBan;

    @Column(name = "ten_san_pham", nullable = false, length = 255)
    private String tenSanPham;

    @Column(name = "nhan_phien_ban", nullable = false, length = 150)
    private String nhanPhienBan;

    @Column(name = "so_luong", nullable = false)
    private int soLuong;

    @Column(name = "don_gia", nullable = false, precision = 15, scale = 0)
    private BigDecimal donGia;

    @Column(name = "giam_gia", nullable = false, precision = 15, scale = 0)
    private BigDecimal giamGia = BigDecimal.ZERO;

    @Column(name = "thanh_tien", nullable = false, precision = 15, scale = 0)
    private BigDecimal thanhTien;
}
