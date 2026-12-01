package fit.iuh.smartphone.service.khachhang.xacthuc;

import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Unit test kich hoat tai khoan qua email (dac ta 2.2). Redis/mail bi mock. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class KichHoatTaiKhoanServiceTest {

    @Mock TaiKhoanRepository taiKhoanRepository;
    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> ops;
    @Mock JavaMailSender mailSender;
    @Mock SpringTemplateEngine templateEngine;

    KichHoatTaiKhoanService service;

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(ops);
        // nguoiGui rong -> khong gui mail that, chi in link ra log
        service = new KichHoatTaiKhoanService(taiKhoanRepository, redis, mailSender, templateEngine,
                "", "http://localhost:8086/", 24);
    }

    @Test
    @DisplayName("Gửi email kích hoạt: Redis chỉ lưu băm của token, TTL 24 giờ")
    void luuTokenDaBam() {
        service.guiEmailKichHoat(taiKhoan(7L, false));

        var khoa = ArgumentCaptor.forClass(String.class);
        verify(ops).set(khoa.capture(), eq("7"), eq(Duration.ofHours(24)));
        assertTrue(khoa.getValue().startsWith(KichHoatTaiKhoanService.KHOA_TOKEN));
        assertEquals(KichHoatTaiKhoanService.KHOA_TOKEN.length() + 64, khoa.getValue().length());
        verifyNoInteractions(mailSender);
    }

    @Test
    @DisplayName("Token đúng -> bật da_kich_hoat, token bị xóa (dùng 1 lần)")
    void kichHoatThanhCong() {
        var token = "a".repeat(43);
        var tk = taiKhoan(7L, false);
        when(ops.getAndDelete(KichHoatTaiKhoanService.KHOA_TOKEN + KichHoatTaiKhoanService.bam(token))).thenReturn("7");
        when(taiKhoanRepository.findById(7L)).thenReturn(Optional.of(tk));

        service.kichHoat(token);

        assertTrue(tk.isDaKichHoat());
    }

    @Test
    @DisplayName("Token hết hạn / đã dùng -> báo lỗi, không đụng tài khoản")
    void tokenHetHan() {
        when(ops.getAndDelete(anyString())).thenReturn(null);

        assertThrows(NghiepVuException.class, () -> service.kichHoat("b".repeat(43)));
        verifyNoInteractions(taiKhoanRepository);
    }

    @Test
    @DisplayName("Token sai định dạng -> báo lỗi, không tra Redis")
    void tokenSaiDinhDang() {
        assertThrows(NghiepVuException.class, () -> service.kichHoat("<script>"));
        assertThrows(NghiepVuException.class, () -> service.kichHoat(null));
        verify(ops, never()).getAndDelete(anyString());
    }

    @Test
    @DisplayName("Gửi lại: tài khoản đã kích hoạt -> không tạo token mới")
    void guiLaiTaiKhoanDaKichHoat() {
        when(taiKhoanRepository.findByEmail("da@example.com")).thenReturn(Optional.of(taiKhoan(1L, true)));

        service.guiLai("da@example.com");

        verify(ops, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("Gửi lại: email không tồn tại -> im lặng, không lộ thông tin")
    void guiLaiEmailKhongTonTai() {
        when(taiKhoanRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.guiLai("khong@example.com"));
        verify(ops, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("Gửi lại 2 lần trong 60 giây -> lần 2 bị chặn")
    void guiLaiBiGioiHan() {
        when(taiKhoanRepository.findByEmail("moi@example.com")).thenReturn(Optional.of(taiKhoan(5L, false)));
        when(ops.setIfAbsent(eq(KichHoatTaiKhoanService.KHOA_GIOI_HAN + 5), eq("1"), any(Duration.class)))
                .thenReturn(true, false);

        service.guiLai("moi@example.com");
        service.guiLai("moi@example.com");

        verify(ops, times(1)).set(startsWith(KichHoatTaiKhoanService.KHOA_TOKEN), eq("5"), any(Duration.class));
    }

    @Test
    @DisplayName("chuaKichHoat: phân biệt chưa kích hoạt với email lạ")
    void chuaKichHoat() {
        when(taiKhoanRepository.findByEmail("moi@example.com")).thenReturn(Optional.of(taiKhoan(5L, false)));
        when(taiKhoanRepository.findByEmail("la@example.com")).thenReturn(Optional.empty());

        assertTrue(service.chuaKichHoat("moi@example.com"));
        assertFalse(service.chuaKichHoat("la@example.com"));
        assertFalse(service.chuaKichHoat(" "));
    }

    private static TaiKhoan taiKhoan(Long id, boolean daKichHoat) {
        var tk = new TaiKhoan();
        tk.setId(id);
        tk.setEmail("tk" + id + "@example.com");
        tk.setHoTen("Khach " + id);
        tk.setVaiTro(VaiTro.CUSTOMER);
        tk.setDaKichHoat(daKichHoat);
        return tk;
    }
}
