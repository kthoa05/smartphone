package fit.iuh.smartphone.entity.taikhoan;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Hạng thành viên: DONG / BAC / VANG / KIM_CUONG theo tong_tien_toi_thieu. */
@Entity
@Table(name = "hang_thanh_vien")
@Getter
@Setter
@NoArgsConstructor
public class HangThanhVien {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "ma_hang", nullable = false, unique = true, length = 20)
    private String maHang;

    @Column(name = "ten_hang", nullable = false, length = 50)
    private String tenHang;

    @Column(name = "thu_tu", nullable = false, unique = true)
    private Integer thuTu;

    @Column(name = "tong_tien_toi_thieu", nullable = false, precision = 15, scale = 0)
    private BigDecimal tongTienToiThieu;

    @Column(name = "mo_ta_quyen_loi", length = 1000)
    private String moTaQuyenLoi;
}
