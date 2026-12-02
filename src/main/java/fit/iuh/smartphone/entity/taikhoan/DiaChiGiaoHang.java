package fit.iuh.smartphone.entity.taikhoan;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Sổ địa chỉ giao hàng của khách (bảng dia_chi_giao_hang). Mỗi khách dùng 1 địa chỉ mặc định. */
@Entity
@Table(name = "dia_chi_giao_hang")
@Getter
@Setter
@NoArgsConstructor
public class DiaChiGiaoHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "khach_hang_id", nullable = false)
    private Long khachHangId;

    @Column(name = "ten_nguoi_nhan", nullable = false, length = 150)
    private String tenNguoiNhan;

    @Column(name = "so_dien_thoai", nullable = false, length = 20)
    private String soDienThoai;

    @Column(name = "dia_chi_cu_the", nullable = false, length = 255)
    private String diaChiCuThe;

    @Column(name = "phuong_xa", nullable = false, length = 100)
    private String phuongXa;

    @Column(name = "tinh_thanh", nullable = false, length = 100)
    private String tinhThanh;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_dia_chi", nullable = false)
    private LoaiDiaChi loaiDiaChi = LoaiDiaChi.NHA_RIENG;

    @Column(name = "la_mac_dinh", nullable = false)
    private boolean laMacDinh = false;
}
