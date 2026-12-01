package fit.iuh.smartphone.service.khachhang.hangthanhvien;

import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.taikhoan.*;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HangThanhVienServiceTest {
    @Mock KhachHangRepository khachHangRepository;
    @Mock HangThanhVienRepository hangRepository;
    @Mock DonHangRepository donHangRepository;
    @InjectMocks HangThanhVienService service;

    @Test void tinhHangKhachKhongTonTaiThiBaoLoi() {
        when(khachHangRepository.findById(88L)).thenReturn(Optional.empty());
        assertThrows(NghiepVuException.class, () -> service.tinhLaiHang(88L));
    }
}
