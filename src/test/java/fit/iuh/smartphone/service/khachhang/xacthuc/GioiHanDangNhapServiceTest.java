package fit.iuh.smartphone.service.khachhang.xacthuc;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Unit test khóa đăng nhập 5 lần sai liên tiếp / 15 phút (đặc tả 2.3.1). Redis bị mock. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GioiHanDangNhapServiceTest {

    private static final String DEM = GioiHanDangNhapService.KHOA_DEM_SAI + "linh.vu@example.com";
    private static final String KHOA = GioiHanDangNhapService.KHOA_BI_KHOA + "linh.vu@example.com";

    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> ops;
    GioiHanDangNhapService service;

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(ops);
        service = new GioiHanDangNhapService(redis, 5, 15);
    }

    @Test
    @DisplayName("Lần sai đầu tiên: đặt TTL 15 phút cho bộ đếm, còn 4 lần")
    void lanSaiDauTien() {
        when(ops.increment(DEM)).thenReturn(1L);

        assertEquals(4, service.ghiNhanSai("linh.vu@example.com"));
        verify(redis).expire(DEM, Duration.ofMinutes(15));
        verify(ops, never()).set(eq(KHOA), anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("Email khác hoa/thường, có khoảng trắng -> cùng một bộ đếm")
    void chuanHoaEmail() {
        when(ops.increment(DEM)).thenReturn(2L);

        assertEquals(3, service.ghiNhanSai("  Linh.Vu@Example.COM "));
    }

    @Test
    @DisplayName("Lần sai thứ 5: đặt khóa 15 phút, xóa bộ đếm, trả 0")
    void lanSaiThu5() {
        when(ops.increment(DEM)).thenReturn(5L);

        assertEquals(0, service.ghiNhanSai("linh.vu@example.com"));
        verify(ops).set(KHOA, "1", Duration.ofMinutes(15));
        verify(redis).delete(DEM);
    }

    @Test
    @DisplayName("Đang bị khóa còn 61 giây -> báo 2 phút (làm tròn lên)")
    void phutConLai() {
        when(redis.getExpire(KHOA, TimeUnit.SECONDS)).thenReturn(61L);

        assertEquals(2, service.phutConBiKhoa("linh.vu@example.com"));
    }

    @Test
    @DisplayName("Không có khóa (-2) -> 0")
    void khongBiKhoa() {
        when(redis.getExpire(KHOA, TimeUnit.SECONDS)).thenReturn(-2L);

        assertEquals(0, service.phutConBiKhoa("linh.vu@example.com"));
    }

    @Test
    @DisplayName("Đăng nhập đúng -> xóa bộ đếm sai liên tiếp")
    void xoaDem() {
        service.xoaDemSai("linh.vu@example.com");

        verify(redis).delete(DEM);
    }

    @Test
    @DisplayName("Redis lỗi -> không chặn đăng nhập (fail-open)")
    void redisLoi() {
        when(redis.getExpire(anyString(), any(TimeUnit.class))).thenThrow(new RedisConnectionFailureException("down"));
        when(ops.increment(anyString())).thenThrow(new RedisConnectionFailureException("down"));

        assertEquals(0, service.phutConBiKhoa("linh.vu@example.com"));
        assertEquals(5, service.ghiNhanSai("linh.vu@example.com"));
    }
}
