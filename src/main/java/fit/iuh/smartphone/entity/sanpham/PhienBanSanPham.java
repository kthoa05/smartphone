package fit.iuh.smartphone.entity.sanpham;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Phien ban san pham (mau sac / RAM / dung luong). Day la noi luu GIA va TON KHO thuc.
 * "Gia co ban" cua san pham = min(gia) cua cac phien ban.
 */
@Entity
@Table(name = "phien_ban_san_pham")
@Getter
@Setter
@NoArgsConstructor
public class PhienBanSanPham {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "san_pham_id", nullable = false)
    private SanPham sanPham;

    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    @Column(name = "mau_sac", nullable = false, length = 50)
    private String mauSac;

    @Column(length = 20)
    private String ram;

    @Column(name = "dung_luong", length = 20)
    private String dungLuong;

    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal gia;

    /** Gia khuyen mai cua phien ban (khac voucher). Co the null. */
    @Column(name = "gia_giam", precision = 15, scale = 0)
    private BigDecimal giaGiam;

    @Column(name = "so_luong_ton", nullable = false)
    private int soLuongTon = 0;

    @Column(name = "dang_ban", nullable = false)
    private boolean dangBan = true;

    /** Optimistic lock khi tru/cong ton kho. */
    @Version
    @Column(name = "version", nullable = false)
    private int version = 0;

    /** Gia ban thuc te: uu tien gia_giam neu co. */
    public BigDecimal getGiaBan() {
        return giaGiam != null ? giaGiam : gia;
    }
}
