package fit.iuh.smartphone.service.khachhang.taikhoan;

import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ThongKeServiceTest {
    @Mock DonHangRepository donHangRepository;
    @InjectMocks ThongKeService service;

    @Test void khongCoDonHangThiCacThangVanDuocTaoVaSoLieuBangKhong() {
        when(donHangRepository.findByKhachHangTaiKhoanId(9L)).thenReturn(List.of());
        var result = service.thongKe(9L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 31));
        assertEquals(3, result.cacThang().size());
        assertEquals(0, result.tongDon());
        assertEquals(0, result.soDonThanhCong());
        assertEquals(BigDecimal.ZERO, result.tongChi());
        assertEquals(0, result.tyLeHuy());
    }
}
