package fit.iuh.smartphone.dto.khachhang.dathang;

import fit.iuh.smartphone.entity.donhang.PhuongThucThanhToan;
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

    private String maKhuyenMai;

    /** COD hoac VNPAY (dac ta 2.3.2). */
    private PhuongThucThanhToan phuongThucThanhToan = PhuongThucThanhToan.COD;

    public boolean dungDiaChiMoi() {
        return diaChiId == null;
    }
}
