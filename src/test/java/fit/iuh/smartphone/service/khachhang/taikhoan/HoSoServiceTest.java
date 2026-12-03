package fit.iuh.smartphone.service.khachhang.taikhoan;

import fit.iuh.smartphone.repository.taikhoan.*;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.hangthanhvien.HangThanhVienService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HoSoServiceTest {
    @Mock KhachHangRepository khachHangRepository;
    @Mock TaiKhoanRepository taiKhoanRepository;
    @Mock DiaChiGiaoHangRepository diaChiRepository;
    @Mock HangThanhVienRepository hangRepository;
    @Mock DonHangRepository donHangRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock PasswordEncoder passwordEncoder;
    @Mock HangThanhVienService hangThanhVienService;
    @InjectMocks HoSoService service;

    @Test void layHoSoKhongTonTaiThiBaoLoiNghiepVu() {
        when(khachHangRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NghiepVuException.class, () -> service.layHoSo(404L));
    }

    @Test void taoFormKhongTonTaiTaiKhoanThiBaoLoi() {
        when(taiKhoanRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NghiepVuException.class, () -> service.taoForm(404L));
    }
}
