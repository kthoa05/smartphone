package fit.iuh.smartphone.service.khachhang.theodoi;

import fit.iuh.smartphone.entity.hethong.SuKienNguoiDung;
import fit.iuh.smartphone.repository.hethong.SuKienNguoiDungRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * User tracking: sự kiện lưu MongoDB user_event, sản phẩm vừa xem lưu Redis. Chỉ nhận đúng loại sự kiện cho phép,
 * danh tính lấy từ server. Lỗi tracking không bao giờ được làm hỏng thao tác của khách.
 */
@Service
@RequiredArgsConstructor
public class TrackingService {

    public static final String LOAI_XEM = "VIEW_PRODUCT";
    public static final String LOAI_THEM_GIO = "ADD_CART";
    public static final String LOAI_MUA = "PURCHASE";

    private static final Logger log = LoggerFactory.getLogger(TrackingService.class);
    private static final Set<String> LOAI_TU_CLIENT = Set.of(LOAI_XEM, "DWELL", "SEARCH", LOAI_THEM_GIO, "COMPARE");
    private static final int SO_SU_KIEN_MOI_LO = 30;
    private static final int SO_SU_KIEN_MOI_GIO = 500;
    private static final int DO_DAI_TU_KHOA = 100;
    private static final int GIAY_TOI_DA = 3600;
    private static final int SO_SP_VUA_XEM = 10;
    private static final Duration HAN_VUA_XEM = Duration.ofDays(7);
    private static final Duration HAN_SU_KIEN = Duration.ofDays(90);

    private final SuKienNguoiDungRepository suKienRepository;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final MongoTemplate mongoTemplate;

    /** TTL index để MongoDB tự xóa sự kiện cũ. */
    @EventListener(ApplicationReadyEvent.class)
    public void taoIndexHetHan() {
        try {
            mongoTemplate.indexOps(SuKienNguoiDung.class)
                    .ensureIndex(new Index().on("ts", Sort.Direction.ASC).expire(HAN_SU_KIEN));
        } catch (RuntimeException e) {
            log.warn("Khong tao duoc TTL index user_event: {}", e.getMessage());
        }
    }

    /** Ghi 1 lô sự kiện từ trình duyệt. Dữ liệu sai hoặc vượt giới hạn thì bỏ qua. */
    public void ghiTuClient(String duLieu, Long khachHangId, String sessionId) {
        try {
            var ds = objectMapper.readTree(duLieu);
            if (!ds.isArray() || ds.size() > SO_SU_KIEN_MOI_LO || vuotGioiHan(sessionId, ds.size())) {
                return;
            }
            var bayGio = Instant.now();
            var suKien = new ArrayList<SuKienNguoiDung>();
            for (var muc : ds) {
                var loai = muc.path("loai").asText();
                if (LOAI_TU_CLIENT.contains(loai)) {
                    suKien.add(taoSuKien(loai, muc, khachHangId, sessionId, bayGio));
                }
            }
            suKienRepository.saveAll(suKien);
            suKien.stream().filter(e -> LOAI_XEM.equals(e.getLoai()) && e.getSanPhamId() != null)
                    .forEach(e -> ghiVuaXem(khoaVuaXem(khachHangId, sessionId), e.getSanPhamId()));
        } catch (JsonProcessingException e) {
            log.debug("Bo qua su kien tracking sai dinh dang");
        } catch (RuntimeException e) {
            log.warn("Khong ghi duoc tracking: {}", e.getMessage());
        }
    }

    /** Ghi từ server sau khi đặt hàng thành công. */
    public void ghiMuaHang(Long khachHangId, String sessionId) {
        try {
            var suKien = new SuKienNguoiDung();
            suKien.setLoai(LOAI_MUA);
            suKien.setKhachHangId(khachHangId);
            suKien.setSessionId(sessionId);
            suKien.setTs(Instant.now());
            suKienRepository.save(suKien);
        } catch (RuntimeException e) {
            log.warn("Khong ghi duoc su kien mua hang: {}", e.getMessage());
        }
    }

    /** Sản phẩm vừa xem, mới nhất trước. Redis lỗi thì trả rỗng. */
    public List<Long> sanPhamVuaXem(Long khachHangId, String sessionId) {
        try {
            var ds = redis.opsForList().range(khoaVuaXem(khachHangId, sessionId), 0, -1);
            return ds == null ? List.of() : ds.stream().map(Long::valueOf).toList();
        } catch (RuntimeException e) {
            log.warn("Khong doc duoc san pham vua xem: {}", e.getMessage());
            return List.of();
        }
    }

    private static SuKienNguoiDung taoSuKien(String loai, JsonNode muc, Long khachHangId, String sessionId, Instant luc) {
        var suKien = new SuKienNguoiDung();
        suKien.setLoai(loai);
        if (muc.path("sanPhamId").canConvertToLong()) {
            suKien.setSanPhamId(muc.path("sanPhamId").asLong());
        }
        var tuKhoa = muc.path("tuKhoa").asText("").strip();
        if (!tuKhoa.isEmpty()) {
            suKien.setTuKhoa(tuKhoa.length() > DO_DAI_TU_KHOA ? tuKhoa.substring(0, DO_DAI_TU_KHOA) : tuKhoa);
        }
        if (muc.path("giay").canConvertToInt()) {
            suKien.setGiay(Math.min(Math.max(muc.path("giay").asInt(), 0), GIAY_TOI_DA));
        }
        suKien.setKhachHangId(khachHangId);
        suKien.setSessionId(sessionId);
        suKien.setTs(luc);
        return suKien;
    }

    private boolean vuotGioiHan(String sessionId, int soLuong) {
        var khoa = "track:luot:" + sessionId;
        var daGhi = redis.opsForValue().increment(khoa, soLuong);
        if (daGhi != null && daGhi == soLuong) {
            redis.expire(khoa, Duration.ofHours(1));
        }
        return daGhi != null && daGhi > SO_SU_KIEN_MOI_GIO;
    }

    private void ghiVuaXem(String khoa, Long sanPhamId) {
        var id = String.valueOf(sanPhamId);
        redis.opsForList().remove(khoa, 0, id);
        redis.opsForList().leftPush(khoa, id);
        redis.opsForList().trim(khoa, 0, SO_SP_VUA_XEM - 1);
        redis.expire(khoa, HAN_VUA_XEM);
    }

    private static String khoaVuaXem(Long khachHangId, String sessionId) {
        return "recent:" + (khachHangId != null ? "u:" + khachHangId : sessionId);
    }
}
