package fit.iuh.smartphone.service.khachhang.xacthuc;

import fit.iuh.smartphone.dto.khachhang.xacthuc.DangKyForm;
import fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.repository.taikhoan.HangThanhVienRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaiKhoanService {

    private final TaiKhoanRepository taiKhoanRepository;
    private final KhachHangRepository khachHangRepository;
    private final HangThanhVienRepository hangThanhVienRepository;
    private final DiaChiGiaoHangRepository diaChiGiaoHangRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Dang ky tai khoan khach hang moi (Guest -> Customer).
     * Email & SDT phai duy nhat. Dia chi nhap vao luu lam dia chi giao hang mac dinh.
     *
     * LUU Y (base): tai khoan duoc kich hoat ngay (da_kich_hoat = true) de test duoc.
     * Dac ta 2.2 yeu cau gui email kich hoat; TODO: wire email + token Redis activate:{token}.
     */
    @Transactional
    public TaiKhoan dangKy(DangKyForm form) {
        if (taiKhoanRepository.existsByEmail(form.getEmail())) {
            throw new IllegalArgumentException("Email da duoc su dung");
        }
        if (taiKhoanRepository.existsBySoDienThoai(form.getSoDienThoai())) {
            throw new IllegalArgumentException("So dien thoai da duoc su dung");
        }

        var taiKhoan = new TaiKhoan();
        taiKhoan.setEmail(form.getEmail().trim());
        taiKhoan.setSoDienThoai(form.getSoDienThoai().trim());
        taiKhoan.setMatKhauHash(passwordEncoder.encode(form.getMatKhau()));
        taiKhoan.setHoTen(form.getHoTen().trim());
        taiKhoan.setVaiTro(VaiTro.CUSTOMER);
        taiKhoan.setTrangThai(TrangThaiTaiKhoan.HOAT_DONG);
        taiKhoan.setDaKichHoat(true); // TODO: doi thanh false + gui email kich hoat (dac ta 2.2)
        taiKhoan = taiKhoanRepository.save(taiKhoan);

        var hangMacDinh = hangThanhVienRepository.findFirstByOrderByThuTuAsc()
                .orElseThrow(() -> new IllegalStateException("Chua cau hinh hang thanh vien"));

        var khachHang = new KhachHang();
        khachHang.setTaiKhoan(taiKhoan);
        khachHang.setMaKhachHang(sinhMaKhachHang());
        khachHang.setHang(hangMacDinh);
        khachHangRepository.save(khachHang);

        var diaChi = new DiaChiGiaoHang();
        diaChi.setKhachHangId(taiKhoan.getId());
        diaChi.setTenNguoiNhan(form.getHoTen().trim());
        diaChi.setSoDienThoai(form.getSoDienThoai().trim());
        diaChi.setDiaChiCuThe(form.getDiaChiCuThe().trim());
        diaChi.setPhuongXa(form.getPhuongXa().trim());
        diaChi.setTinhThanh(form.getTinhThanh().trim());
        diaChi.setLaMacDinh(true);
        diaChiGiaoHangRepository.save(diaChi);

        return taiKhoan;
    }

    /** Sinh ma khach hang dang KHxxxx, tang dan, tranh trung. */
    private String sinhMaKhachHang() {
        long n = khachHangRepository.count() + 1;
        String ma;
        do {
            ma = String.format("KH%04d", n++);
        } while (khachHangRepository.existsByMaKhachHang(ma));
        return ma;
    }
}
