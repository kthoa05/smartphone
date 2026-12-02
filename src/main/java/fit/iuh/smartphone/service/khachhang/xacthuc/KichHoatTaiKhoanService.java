package fit.iuh.smartphone.service.khachhang.xacthuc;

import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import jakarta.mail.MessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

/**
 * Kích hoạt tài khoản qua email (đặc tả 2.2).
 * Token ngẫu nhiên gửi trong link; Redis chỉ lưu băm SHA-256: activate:{bam} -> taiKhoanId, có TTL, dùng 1 lần.
 * Gọi SAU khi transaction đăng ký đã commit (MariaDB trước, Redis/email sau).
 */
@Service
public class KichHoatTaiKhoanService {

    private static final Logger log = LoggerFactory.getLogger(KichHoatTaiKhoanService.class);
    static final String KHOA_TOKEN = "activate:";
    static final String KHOA_GIOI_HAN = "activate:rate:";
    private static final Duration GIOI_HAN_GUI_LAI = Duration.ofSeconds(60);

    private final TaiKhoanRepository taiKhoanRepository;
    private final StringRedisTemplate redis;
    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;
    private final SecureRandom secureRandom = new SecureRandom();
    private final String nguoiGui;
    private final String baseUrl;
    private final Duration hanToken;

    public KichHoatTaiKhoanService(TaiKhoanRepository taiKhoanRepository, StringRedisTemplate redis,
                                   JavaMailSender mailSender, SpringTemplateEngine templateEngine,
                                   @Value("${spring.mail.username:}") String nguoiGui,
                                   @Value("${app.base-url:http://localhost:8086}") String baseUrl,
                                   @Value("${app.kich-hoat.han-gio:24}") long hanGio) {
        this.taiKhoanRepository = taiKhoanRepository;
        this.redis = redis;
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.nguoiGui = nguoiGui;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.hanToken = Duration.ofHours(hanGio);
    }

    /**
     * Tạo token + gửi email kích hoạt. Lỗi gửi mail KHÔNG làm hỏng đăng ký (tài khoản đã lưu),
     * khách dùng "Gửi lại email kích hoạt" ở trang đăng nhập.
     * Chưa cấu hình MAIL_USERNAME -> in link ra console để chạy thử trên máy dev.
     */
    public void guiEmailKichHoat(TaiKhoan taiKhoan) {
        var token = taoToken();
        var khoa = KHOA_TOKEN + bam(token);
        redis.opsForValue().set(khoa, taiKhoan.getId().toString(), hanToken);
        var lienKet = baseUrl + "/kich-hoat?token=" + token;

        if (nguoiGui.isBlank()) {
            log.warn("[DEV] Chua cau hinh MAIL_USERNAME. Link kich hoat cho tai khoan {}: {}", taiKhoan.getId(), lienKet);
            return;
        }
        try {
            gui(taiKhoan.getEmail(), taiKhoan.getHoTen(), lienKet);
        } catch (RuntimeException e) {
            log.error("Khong gui duoc email kich hoat cho tai khoan {}", taiKhoan.getId(), e);
        }
    }

    /** Bấm link trong email -> bật da_kich_hoat. Token dùng 1 lần (getAndDelete). */
    @Transactional
    public void kichHoat(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{40,60}")) {
            throw new NghiepVuException("Liên kết kích hoạt không hợp lệ.");
        }
        var taiKhoanId = redis.opsForValue().getAndDelete(KHOA_TOKEN + bam(token));
        if (taiKhoanId == null) {
            throw new NghiepVuException("Liên kết kích hoạt đã hết hạn hoặc đã được sử dụng. Vui lòng yêu cầu gửi lại email.");
        }
        var taiKhoan = taiKhoanRepository.findById(Long.valueOf(taiKhoanId))
                .orElseThrow(() -> new NghiepVuException("Tài khoản không tồn tại."));
        taiKhoan.setDaKichHoat(true);
    }

    /**
     * Gửi lại email kích hoạt. Không báo email có tồn tại hay không (tránh dò tìm tài khoản);
     * mỗi tài khoản tối đa 1 lần / 60 giây.
     */
    public void guiLai(String email) {
        if (email == null || email.isBlank() || email.length() > 150) {
            return;
        }
        var taiKhoan = taiKhoanRepository.findByEmail(email.trim())
                .filter(tk -> tk.getVaiTro() == VaiTro.CUSTOMER && !tk.isDaKichHoat());
        if (taiKhoan.isEmpty()) {
            return;
        }
        var duocGui = redis.opsForValue().setIfAbsent(KHOA_GIOI_HAN + taiKhoan.get().getId(), "1", GIOI_HAN_GUI_LAI);
        if (!Boolean.TRUE.equals(duocGui)) {
            return;
        }
        guiEmailKichHoat(taiKhoan.get());
    }

    /** Dùng ở trang đăng nhập: tách "chưa kích hoạt" khỏi "bị khóa" để hiện form gửi lại. */
    @Transactional(readOnly = true)
    public boolean chuaKichHoat(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return taiKhoanRepository.findByEmail(email.trim())
                .map(tk -> !tk.isDaKichHoat())
                .orElse(false);
    }

    private void gui(String nguoiNhan, String hoTen, String lienKet) {
        var duLieu = Map.<String, Object>of("hoTen", hoTen, "lienKet", lienKet, "hanGio", hanToken.toHours());
        var noiDung = templateEngine.process("email/kich-hoat", new Context(null, duLieu));
        var thu = mailSender.createMimeMessage();
        try {
            var helper = new MimeMessageHelper(thu, "UTF-8");
            helper.setFrom(nguoiGui, "AT Mobile");
            helper.setTo(nguoiNhan);
            helper.setSubject("AT Mobile - Kích hoạt tài khoản");
            helper.setText(noiDung, true);
        } catch (MessagingException | UnsupportedEncodingException e) {
            throw new IllegalStateException("Khong tao duoc email", e);
        }
        mailSender.send(thu);
    }

    private String taoToken() {
        var b = new byte[32];
        secureRandom.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    static String bam(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
