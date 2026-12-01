package fit.iuh.smartphone.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.*;

/** Tao va kiem tra JWT (HS256) cap qua cookie ACCESS_TOKEN. */
class JwtServiceTest {

    /** Base64 cua chuoi 51 byte (HS256 can toi thieu 32 byte). */
    private static final String SECRET = "c21hcnRwaG9uZS11bml0LXRlc3Qtc2VjcmV0LWtleS0wMTIzNDU2Nzg5LUFCQ0RFRkdI";
    private static final String SECRET_KHAC = "b3RoZXItc2VjcmV0LWtleS1vdGhlci1zZWNyZXQta2V5LW90aGVyLXNlY3JldC1rZXk=";

    private static UserDetails nguoiDung(String email, String vaiTro) {
        return User.withUsername(email).password("x").roles(vaiTro).build();
    }

    @Test
    void tokenSinhRaDocLaiDuocEmail() {
        var jwt = new JwtService(SECRET, 60_000);
        var token = jwt.generateToken(nguoiDung("khach@example.com", "CUSTOMER"));
        assertEquals("khach@example.com", jwt.extractUsername(token));
    }

    @Test
    void tokenCoBaPhanNganCachBangDauCham() {
        var jwt = new JwtService(SECRET, 60_000);
        var token = jwt.generateToken(nguoiDung("a@example.com", "ADMIN"));
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    void haiNguoiDungKhacNhauCoTokenKhacNhau() {
        var jwt = new JwtService(SECRET, 60_000);
        var t1 = jwt.generateToken(nguoiDung("a@example.com", "CUSTOMER"));
        var t2 = jwt.generateToken(nguoiDung("b@example.com", "CUSTOMER"));
        assertNotEquals(t1, t2);
    }

    @Test
    void tokenBiThayNoiDungGiuNguyenChuKyBiTuChoi() {
        var jwt = new JwtService(SECRET, 60_000);
        var cuaKhach = jwt.generateToken(nguoiDung("khach@example.com", "CUSTOMER")).split("\\.");
        var cuaAdmin = jwt.generateToken(nguoiDung("admin@example.com", "ADMIN")).split("\\.");
        // header + payload cua admin nhung chu ky cua khach -> chu ky khong khop
        var gia = cuaAdmin[0] + "." + cuaAdmin[1] + "." + cuaKhach[2];
        assertThrows(JwtException.class, () -> jwt.extractUsername(gia));
    }

    @Test
    void tokenKyBangKhoaKhacBiTuChoi() {
        var nguon = new JwtService(SECRET_KHAC, 60_000);
        var dich = new JwtService(SECRET, 60_000);
        var token = nguon.generateToken(nguoiDung("a@example.com", "CUSTOMER"));
        assertThrows(JwtException.class, () -> dich.extractUsername(token));
    }

    @Test
    void tokenHetHanBiTuChoi() {
        var jwt = new JwtService(SECRET, -1_000);
        var token = jwt.generateToken(nguoiDung("a@example.com", "CUSTOMER"));
        assertThrows(JwtException.class, () -> jwt.extractUsername(token));
    }

    @Test
    void chuoiRacKhongPhaiJwtBiTuChoi() {
        var jwt = new JwtService(SECRET, 60_000);
        assertThrows(JwtException.class, () -> jwt.extractUsername("khong-phai-jwt"));
    }

    @Test
    void doiMiligiayRaGiayChoCookie() {
        assertEquals(86_400L, new JwtService(SECRET, 86_400_000).getExpirationSeconds());
        assertEquals("ACCESS_TOKEN", JwtService.COOKIE_NAME);
    }
}
