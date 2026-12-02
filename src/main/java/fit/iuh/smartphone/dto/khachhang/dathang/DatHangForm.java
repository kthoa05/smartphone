package fit.iuh.smartphone.dto.khachhang.dathang;

import fit.iuh.smartphone.entity.donhang.PhuongThucThanhToan;
import lombok.Getter;
import lombok.Setter;

/**
 * Form trang đặt hàng. KHÔNG có khachHangId / giá: suy ra từ JWT và đọc lại MariaDB.
 * diaChiId != null -> dùng địa chỉ trong sổ; null -> nhập địa chỉ mới (các trường bên dưới).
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
    /** Lưu địa chỉ mới vào sổ địa chỉ. */
    private boolean luuDiaChi = true;

    private String ghiChu;

    private String maKhuyenMai;

    /** COD hoặc VNPAY (đặc tả 2.3.2). */
    private PhuongThucThanhToan phuongThucThanhToan = PhuongThucThanhToan.COD;

    public boolean dungDiaChiMoi() {
        return diaChiId == null;
    }
}
