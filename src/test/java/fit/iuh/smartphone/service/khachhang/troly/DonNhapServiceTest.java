package fit.iuh.smartphone.service.khachhang.troly;

import com.fasterxml.jackson.databind.ObjectMapper;
import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class DonNhapServiceTest {
    @Mock StringRedisTemplate redis;
    @Mock ObjectMapper objectMapper;
    @Mock GioHangService gioHangService;
    @Mock DatHangService datHangService;
    @Mock DiaChiGiaoHangRepository diaChiRepository;
    @InjectMocks DonNhapService service;

    @Test void tuChoiSoLuongKhongHopLeTruocKhiGhiRedis() {
        assertThrows(NghiepVuException.class, () -> service.tao("chat-1", 5L, 9L, 0));
    }
}
