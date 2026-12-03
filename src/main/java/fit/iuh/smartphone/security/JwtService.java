package fit.iuh.smartphone.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.stream.Collectors;

/** Tạo & kiểm tra JWT (HS256). Token được đặt trong cookie HttpOnly ACCESS_TOKEN. */
@Service
public class JwtService {

    public static final String COOKIE_NAME = "ACCESS_TOKEN";

    private final SecretKey key;
    private final long expirationMs;

    /**
     * Đọc khóa bí mật (base64, app.jwt.secret = biến môi trường JWT_SECRET) và thời hạn token (app.jwt.expiration-ms, mặc định 24 giờ).
     * Khóa này dùng để KÝ và KIỂM TRA chữ ký HS256; ai có khóa mới tạo được token hợp lệ.
     */
    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-ms}") long expirationMs) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.expirationMs = expirationMs;
    }

    /**
     * Tạo JWT sau khi đăng nhập đúng. Payload: sub = email, roles, iat (lúc tạo), exp (hết hạn); ký HS256 bằng khóa bí mật.
     * Payload chỉ mã hóa base64 (ai cũng đọc được) nên tuyệt đối không đưa mật khẩu vào đây.
     */
    public String generateToken(UserDetails user) {
        var roles = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));
        var now = new Date();
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("roles", roles)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(key)
                .compact();
    }

    /** Ném JwtException nếu token sai chữ ký, sai định dạng hoặc hết hạn. */
    public String extractUsername(String token) throws JwtException {
        return parseClaims(token).getSubject();
    }

    /** Giải mã + kiểm tra token: sai chữ ký, sai định dạng hoặc hết hạn thì ném JwtException. Hợp lệ thì trả về payload (claims). */
    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000;
    }
}
