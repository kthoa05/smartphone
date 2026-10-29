package fit.iuh.smartphone.dto;

import fit.iuh.smartphone.entity.PhuongThucThanhToan;
import lombok.Getter;
import lombok.Setter;

/**
 * Form trang dat hang. KHONG co khachHangId / gia: suy ra tu JWT va doc lai MariaDB.
 * diaChiId != null -> dung dia chi trong so; null -> nhap dia chi moi (cac truong ben duoi).
 */
@Getter
@Setter
public class DatHangForm {

    private Long diaChiId;

    private String tenNguoiNhan;
    private String soDienThoaiNhan;
    private String diaChiCuThe;
    private String phuongXa;
    private String tinhThanh;
    /** Luu dia chi moi vao so dia chi. */
    private boolean luuDiaChi = true;

    private String ghiChu;

    private PhuongThucThanhToan phuongThucThanhToan = PhuongThucThanhToan.COD;

    private String maKhuyenMai;

    public boolean dungDiaChiMoi() {
        return diaChiId == null;
    }
}
