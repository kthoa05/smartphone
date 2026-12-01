package fit.iuh.smartphone.service.khachhang.taikhoan;

import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiaChiServiceTest {
    @Mock DiaChiGiaoHangRepository diaChiRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks DiaChiService service;

    @Test void demTraVeSoLuongTuRepository() {
        when(diaChiRepository.countByKhachHangId(7L)).thenReturn(2L);
        assertEquals(2L, service.dem(7L));
    }

    @Test void layDiaChiKhongThuocKhachHangThiBaoLoi() {
        when(diaChiRepository.findByIdAndKhachHangId(3L, 7L)).thenReturn(Optional.empty());
        assertThrows(NghiepVuException.class, () -> service.lay(3L, 7L));
    }

    @Test void khongChoXoaDiaChiMacDinh() {
        var dc = new fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang();
        dc.setLaMacDinh(true);
        when(diaChiRepository.findByIdAndKhachHangId(3L, 7L)).thenReturn(Optional.of(dc));
        assertThrows(NghiepVuException.class, () -> service.xoa(3L, 7L, "127.0.0.1"));
        verify(diaChiRepository, never()).delete(any());
    }
}
