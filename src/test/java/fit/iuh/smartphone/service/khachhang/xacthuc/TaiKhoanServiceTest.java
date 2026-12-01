package fit.iuh.smartphone.service.khachhang.xacthuc;

import fit.iuh.smartphone.dto.khachhang.xacthuc.DangKyForm;
import fit.iuh.smartphone.repository.taikhoan.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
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
}
