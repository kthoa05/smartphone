package fit.iuh.smartphone.service.khachhang.xacthuc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Khoa dang nhap tam thoi khi sai mat khau nhieu lan lien tiep (dac ta 2.3.1).
 * Redis: auth:fail:{email} dem so lan sai, auth:lock:{email} = dang bi khoa; ca hai co TTL.
 * Dang nhap dung thi xoa bo dem (vi la "lien tiep").
 * Redis loi -> bo qua gioi han (fail-open) de khong chan dang nhap cua moi nguoi.
 */
@Service
public class GioiHanDangNhapService {

    private static final Logger log = LoggerFactory.getLogger(GioiHanDangNhapService.class);
    static final String KHOA_DEM_SAI = "auth:fail:";
    static final String KHOA_BI_KHOA = "auth:lock:";

    private final StringRedisTemplate redis;
    private final int soLanSaiToiDa;
    private final Duration thoiGianKhoa;

    public GioiHanDangNhapService(StringRedisTemplate redis,
                                  @Value("${app.dang-nhap.so-lan-sai-toi-da:5}") int soLanSaiToiDa,
                                  @Value("${app.dang-nhap.khoa-phut:15}") long khoaPhut) {
        this.redis = redis;
        this.soLanSaiToiDa = soLanSaiToiDa;
        this.thoiGianKhoa = Duration.ofMinutes(khoaPhut);
    }

    /** So phut con bi khoa (lam tron len); 0 = khong bi khoa. */
    public long phutConBiKhoa(String email) {
        try {
            var giay = redis.getExpire(KHOA_BI_KHOA + chuanHoa(email), TimeUnit.SECONDS);
            if (giay == null || giay <= 0) {
                return 0;
            }
            return (giay + 59) / 60;
        } catch (DataAccessException e) {
            log.warn("Khong doc duoc trang thai khoa dang nhap: {}", e.getMessage());
            return 0;
        }
    }

    /**
     * Ghi nhan 1 lan sai mat khau. Tra ve so lan con duoc thu; 0 = vua bi khoa.
     * Bo dem song trong cung khoang thoi gian khoa, qua han thi tu dem lai tu dau.
     */
    public int ghiNhanSai(String email) {
        var e = chuanHoa(email);
        try {
            var soLanSai = redis.opsForValue().increment(KHOA_DEM_SAI + e);
            if (soLanSai == null) {
                return soLanSaiToiDa;
            }
            if (soLanSai == 1) {
                redis.expire(KHOA_DEM_SAI + e, thoiGianKhoa);
            }
            if (soLanSai >= soLanSaiToiDa) {
                redis.opsForValue().set(KHOA_BI_KHOA + e, "1", thoiGianKhoa);
                redis.delete(KHOA_DEM_SAI + e);
                log.warn("Tam khoa dang nhap {} phut sau {} lan sai", thoiGianKhoa.toMinutes(), soLanSaiToiDa);
                return 0;
            }
            return (int) (soLanSaiToiDa - soLanSai);
        } catch (DataAccessException ex) {
            log.warn("Khong ghi duoc so lan dang nhap sai: {}", ex.getMessage());
            return soLanSaiToiDa;
        }
    }

    /** Dang nhap thanh cong -> chuoi sai lien tiep bi ngat. */
    public void xoaDemSai(String email) {
        try {
            redis.delete(KHOA_DEM_SAI + chuanHoa(email));
        } catch (DataAccessException e) {
            log.warn("Khong xoa duoc bo dem dang nhap sai: {}", e.getMessage());
        }
    }

    public long getThoiGianKhoaPhut() {
        return thoiGianKhoa.toMinutes();
    }

    private static String chuanHoa(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
