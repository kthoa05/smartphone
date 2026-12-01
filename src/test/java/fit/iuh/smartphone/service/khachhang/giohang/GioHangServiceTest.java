package fit.iuh.smartphone.service.khachhang.giohang;

import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GioHangServiceTest {
    @Mock PhienBanSanPhamRepository phienBanRepository;
    @Mock SanPhamNoiDungRepository noiDungRepository;
    @Mock StringRedisTemplate redis;
    @Mock HttpSession session;
    @InjectMocks GioHangService service;

    @Test void demMatHangSessionNullBangKhong() { assertEquals(0, service.demMatHang(null)); }

    @Test void datMaTuDongChuanHoaVaInHoa() {
        service.datMa(session, "  atmobile10  ");
        verify(session).setAttribute(GioHangService.SESSION_KEY_MA, "ATMobile10".toUpperCase());
    }

    @Test void datMaRongThiXoaMaCu() {
        service.datMa(session, "  ");
        verify(session).removeAttribute(GioHangService.SESSION_KEY_MA);
    }

    @Test void tuChoiSoLuongThemNhoHonMot() {
        assertThrows(NghiepVuException.class, () -> service.them(session, 10L, 0));
        verifyNoInteractions(phienBanRepository);
    }
}
