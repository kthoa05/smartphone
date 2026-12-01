package fit.iuh.smartphone.service.khachhang.xacthuc;

import fit.iuh.smartphone.dto.khachhang.xacthuc.DangKyForm;
import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.repository.taikhoan.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaiKhoanServiceTest {
    @Mock TaiKhoanRepository taiKhoanRepository;
    @Mock KhachHangRepository khachHangRepository;
    @Mock HangThanhVienRepository hangThanhVienRepository;
    @Mock DiaChiGiaoHangRepository diaChiGiaoHangRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks TaiKhoanService service;

    @Test void tuChoiDangKyNeuEmailDaTonTai() {
        var form = new DangKyForm();
        form.setEmail("used@example.com");
        when(taiKhoanRepository.existsByEmail("used@example.com")).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.dangKy(form));
        verify(taiKhoanRepository, never()).save(any());
    }

    @Test void dangKyMoiChuaKichHoat() {
        var form = new DangKyForm();
        form.setEmail("moi@example.com");
        form.setSoDienThoai("0912345678");
        form.setMatKhau("Password@123");
        form.setHoTen("Khach Moi");
        form.setDiaChiCuThe("12 Nguyen Van Bao");
        form.setPhuongXa("Phuong 4");
        form.setTinhThanh("TP. Ho Chi Minh");
        when(taiKhoanRepository.save(any(TaiKhoan.class))).thenAnswer(inv -> {
            TaiKhoan tk = inv.getArgument(0);
            tk.setId(10L);
            return tk;
        });
        when(hangThanhVienRepository.findFirstByOrderByThuTuAsc()).thenReturn(Optional.of(new HangThanhVien()));

        var taiKhoan = service.dangKy(form);

        assertFalse(taiKhoan.isDaKichHoat(), "Dac ta 2.2: phai bam link email moi dang nhap duoc");
        assertFalse(taiKhoan.isDangNhapDuoc());
    }
}
