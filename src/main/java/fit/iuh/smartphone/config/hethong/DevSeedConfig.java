package fit.iuh.smartphone.config.hethong;

import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

/**
 * CHI chay khi bat profile "seed-dev":
 *   ./mvnw spring-boot:run -Dspring-boot.run.profiles=seed-dev
 *
 * Dat lai mat khau cho 2 tai khoan demo ve gia tri da biet (encode bang chinh encoder cua app)
 * de test dang nhap, vi seed goc chi co hash BCrypt khong biet plaintext.
 * KHONG bat profile nay o moi truong that.
 */
@Configuration
@Profile("seed-dev")
@RequiredArgsConstructor
public class DevSeedConfig implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevSeedConfig.class);
    private static final String DEMO_PASSWORD = "Password@123";

    private final TaiKhoanRepository taiKhoanRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        datLaiMatKhau("admin@dienthoai.vn");
        datLaiMatKhau("linh.vu@example.com");
        log.warn("[seed-dev] Da dat lai mat khau demo = '{}' cho admin@dienthoai.vn & linh.vu@example.com",
                DEMO_PASSWORD);
    }

    private void datLaiMatKhau(String email) {
        taiKhoanRepository.findByEmail(email).ifPresentOrElse(tk -> {
            tk.setMatKhauHash(passwordEncoder.encode(DEMO_PASSWORD));
            taiKhoanRepository.save(tk);
        }, () -> log.warn("[seed-dev] Khong tim thay tai khoan {}", email));
    }
}
