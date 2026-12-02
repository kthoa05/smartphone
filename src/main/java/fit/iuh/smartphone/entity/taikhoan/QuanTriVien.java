package fit.iuh.smartphone.entity.taikhoan;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Hồ sơ quản trị viên (bảng quan_tri_vien). PK đồng thời là FK trỏ về tai_khoan.id. */
@Entity
@Table(name = "quan_tri_vien")
@Getter
@Setter
@NoArgsConstructor
public class QuanTriVien {

    @Id
    @Column(name = "tai_khoan_id")
    private Long taiKhoanId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tai_khoan_id")
    private TaiKhoan taiKhoan;

    @Column(name = "ma_admin", nullable = false, unique = true, length = 30)
    private String maAdmin;
}
