package fit.iuh.smartphone.service.khachhang.theodoi;

import com.fasterxml.jackson.databind.ObjectMapper;
import fit.iuh.smartphone.repository.hethong.SuKienNguoiDungRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrackingServiceTest {
    @Mock SuKienNguoiDungRepository suKienRepository;
    @Mock StringRedisTemplate redis;
    @Mock ObjectMapper objectMapper;
    @Mock MongoTemplate mongoTemplate;
    @InjectMocks TrackingService service;

    @Test void loiRedisKhiDocLichSuTraDanhSachRong() {
        when(redis.opsForList()).thenThrow(new IllegalStateException("Redis unavailable"));
        assertTrue(service.sanPhamVuaXem(10L, "session").isEmpty());
    }

    @Test void ghiMuaHangKhongNemLoiKhiRepositoryGapSuCo() {
        doThrow(new IllegalStateException("Mongo unavailable")).when(suKienRepository).save(any());
        assertDoesNotThrow(() -> service.ghiMuaHang(10L, "session"));
    }
}
