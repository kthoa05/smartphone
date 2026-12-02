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
 * Khóa đăng nhập tạm thời khi sai mật khẩu nhiều lần liên tiếp (đặc tả 2.3.1).
 * Redis: auth:fail:{email} đếm số lần sai, auth:lock:{email} = đang bị khóa; cả hai có TTL.
 * Đăng nhập đúng thì xóa bộ đếm (vì là "liên tiếp").
 * Redis lỗi -> bỏ qua giới hạn (fail-open) để không chặn đăng nhập của mọi người.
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

    /** Số phút còn bị khóa (làm tròn lên); 0 = không bị khóa. */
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
     * Ghi nhận 1 lần sai mật khẩu. Trả về số lần còn được thử; 0 = vừa bị khóa.
     * Bộ đếm sống trong cùng khoảng thời gian khóa, quá hạn thì tự đếm lại từ đầu.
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

    /** Đăng nhập thành công -> chuỗi sai liên tiếp bị ngắt. */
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
