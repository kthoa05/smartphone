package fit.iuh.smartphone.service.khachhang.atpay;

import fit.iuh.smartphone.repository.atpay.*;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AtPayServiceTest {
    @Mock ViAtPayRepository viRepository;
    @Mock GiaoDichAtPayRepository giaoDichRepository;
    @InjectMocks AtPayService service;

    @Test void soDuKhongCoBanGhiDuocHieuLaKhong() {
        when(viRepository.laySoDu(1L)).thenReturn(Optional.empty());
        assertEquals(BigDecimal.ZERO, service.laySoDu(1L));
    }

    @Test void tienApDungKhongVuotSoDu() {
        when(viRepository.laySoDu(1L)).thenReturn(Optional.of(new BigDecimal("50000")));
        assertEquals(new BigDecimal("50000"), service.tinhTienApDung(1L, new BigDecimal("90000")));
    }

    @Test void tuChoiKhoangNgayKhongHopLe() {
        assertThrows(NghiepVuException.class, () -> service.xem(1L, null,
                LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1), 0));
        verifyNoInteractions(giaoDichRepository);
    }
}
