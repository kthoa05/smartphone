package fit.iuh.smartphone.dto.quantri.kinhdoanh;

import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;

/**
 * 1 dong trong trang quan ly tai khoan (dac ta 2.4.2). Chi gom truong can hien thi:
 * KHONG co mat_khau_hash, khong tra entity ra view.
 */
public record TaiKhoanAdminView(Long id, String hoTen, String email, String soDienThoai, VaiTro vaiTro,
                                TrangThaiTaiKhoan trangThai, boolean daKichHoat, String lyDoKhoa,
                                boolean laKhachHang, Integer hangId, String tenHang,
                                boolean laSinhVien, String emailSinhVien) {

    /** khach = null voi tai khoan ADMIN (khong co ho so khach hang). */
    public static TaiKhoanAdminView tu(TaiKhoan tk, KhachHang khach) {
        var hang = khach == null ? null : khach.getHang();
        return new TaiKhoanAdminView(tk.getId(), tk.getHoTen(), tk.getEmail(), tk.getSoDienThoai(), tk.getVaiTro(),
                tk.getTrangThai(), tk.isDaKichHoat(), tk.getLyDoKhoa(),
                khach != null, hang == null ? null : hang.getId(), hang == null ? null : hang.getTenHang(),
                khach != null && khach.isLaSinhVien(), khach == null ? null : khach.getEmailSinhVien());
    }

    public boolean dangHoatDong() {
        return trangThai == TrangThaiTaiKhoan.HOAT_DONG;
    }
}
