package fit.iuh.smartphone.service.quantri.matkhau;

import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/** Reset mat khau admin: token ngau nhien, luu SHA-256 vao Redis, TTL 15 phut, su dung 1 lan. */
@Service
@RequiredArgsConstructor
public class AdminPasswordResetService {
    private final TaiKhoanRepository accounts;
    private final StringRedisTemplate redis;
    private final JavaMailSender mail;
    private final PasswordEncoder encoder;
    @Value("${spring.mail.username:}") private String from;
    @Value("${app.public-base-url:http://localhost:8086}") private String baseUrl;
    private final SecureRandom secureRandom=new SecureRandom();
    private String digest(String token){
        try{var md=MessageDigest.getInstance("SHA-256");return HexFormat.of().formatHex(md.digest(token.getBytes(StandardCharsets.US_ASCII)));}
        catch(Exception e){throw new IllegalStateException("Không tạo được mã bảo mật",e);}
    }
    public boolean emailReady(){return from!=null&&!from.isBlank();}
    public void request(String email){
        if(email==null || email.length()>150 || !emailReady())return;
        var maybe=accounts.findByEmail(email.strip().toLowerCase(Locale.ROOT));
        if(maybe.isEmpty()||maybe.get().getVaiTro()!=VaiTro.ADMIN)return; // khong lo email co ton tai
        String rateKey="admin:reset:rate:"+maybe.get().getId();
        if(!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(rateKey,"1",Duration.ofSeconds(60))))return;
        var bytes=new byte[32];secureRandom.nextBytes(bytes);
        var token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var key="admin:reset:"+digest(token);
        redis.opsForValue().set(key,maybe.get().getId().toString(),Duration.ofMinutes(15));
        var msg=new SimpleMailMessage();msg.setFrom(from);msg.setTo(maybe.get().getEmail());
        msg.setSubject("AT Mobile - Đặt lại mật khẩu quản trị");
        msg.setText("Bạn vừa yêu cầu đặt lại mật khẩu quản trị. Liên kết chỉ sử dụng một lần và hết hạn sau 15 phút:\n"
            +baseUrl+"/admin/dat-lai-mat-khau?token="+token+"\nNếu bạn không yêu cầu, hãy bỏ qua email này.");
        try{mail.send(msg);}catch(RuntimeException ex){redis.delete(key);throw new NghiepVuException("Không thể gửi email. Kiểm tra cấu hình SMTP.");}
    }
    public boolean valid(String token){
        return token!=null && token.matches("[a-zA-Z0-9_-]{40,60}") && Boolean.TRUE.equals(redis.hasKey("admin:reset:"+digest(token)));
    }
    @Transactional
    public void update(String token,String matKhau,String nhapLai){
        if(matKhau==null || matKhau.length()<8 || matKhau.length()>72 || !matKhau.equals(nhapLai))
            throw new NghiepVuException("Mật khẩu phải có 8–72 ký tự và nhập lại trùng khớp.");
        if(!valid(token))throw new NghiepVuException("Liên kết không hợp lệ hoặc đã hết hạn.");
        var value=redis.opsForValue().getAndDelete("admin:reset:"+digest(token));
        if(value==null)throw new NghiepVuException("Liên kết đã được sử dụng.");
        var user=accounts.findById(Long.valueOf(value)).orElseThrow(()->new NghiepVuException("Tài khoản không tồn tại."));
        if(user.getVaiTro()!=VaiTro.ADMIN)throw new NghiepVuException("Tài khoản không hợp lệ.");
        user.setMatKhauHash(encoder.encode(matKhau));
        accounts.save(user);
    }
}
