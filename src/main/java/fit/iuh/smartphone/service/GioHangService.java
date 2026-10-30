package fit.iuh.smartphone.service;

import fit.iuh.smartphone.dto.DongGioHang;
import fit.iuh.smartphone.entity.PhienBanSanPham;
import fit.iuh.smartphone.entity.SanPhamNoiDung;
import fit.iuh.smartphone.entity.TrangThaiSanPham;
import fit.iuh.smartphone.repository.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.SanPhamNoiDungRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Gio hang luu o Redis (CSDL 2.2): key cart:{sessionId}, kieu hash, field = phienBanId,
 * value = soLuong. Chi giu id + so luong; gia & ton luon doc lai tu MariaDB khi hien thi / dat hang.
 */
@Service
@RequiredArgsConstructor
public class GioHangService {

    static final String KEY_PREFIX = "cart:";
    static final Duration TTL = Duration.ofDays(1);
    /** Ma giam gia khach dang chon o trang gio (de trong Session). */
    static final String SESSION_KEY_MA = "GIO_HANG_MA";
    /** San pham khach dang "Mua ngay" (de trong Session, tach khoi gio hang). */
    static final String SESSION_KEY_MUA_NGAY = "MUA_NGAY";

    private final PhienBanSanPhamRepository phienBanRepository;
    private final SanPhamNoiDungRepository noiDungRepository;
    private final StringRedisTemplate redis;

    private static String khoa(HttpSession session) {
        return KEY_PREFIX + session.getId();
    }

    private HashOperations<String, String, String> hash() {
        return redis.opsForHash();
    }

    public Map<Long, Integer> layGio(HttpSession session) {
        var gio = new TreeMap<Long, Integer>();
        hash().entries(khoa(session)).forEach((field, value) -> {
            try {
                gio.put(Long.valueOf(field), Integer.valueOf(value));
            } catch (NumberFormatException ignored) {
            }
        });
        return gio;
    }

    public boolean trong(HttpSession session) {
        var n = hash().size(khoa(session));
        return n == null || n == 0;
    }

    /** Tong so luong trong gio (badge header). Redis loi / session null thi tra 0. */
    public int demSoLuong(HttpSession session) {
        if (session == null) {
            return 0;
        }
        try {
            return hash().values(khoa(session)).stream().mapToInt(v -> {
                try {
                    return Integer.parseInt(v);
                } catch (NumberFormatException e) {
                    return 0;
                }
            }).sum();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** Xoa gio theo id session (listener goi khi session bi huy). */
    public void xoaTheoSessionId(String sessionId) {
        try {
            redis.delete(KEY_PREFIX + sessionId);
        } catch (RuntimeException ignored) {
        }
    }

    public String layMa(HttpSession session) {
        return (String) session.getAttribute(SESSION_KEY_MA);
    }

    public void datMa(HttpSession session, String ma) {
        if (ma == null || ma.isBlank()) {
            session.removeAttribute(SESSION_KEY_MA);
        } else {
            session.setAttribute(SESSION_KEY_MA, ma.trim().toUpperCase());
        }
    }

    public void boMa(HttpSession session) {
        session.removeAttribute(SESSION_KEY_MA);
    }

    /** Them phien ban vao gio (cong don so luong). So luong khong vuot ton kho. */
    public void them(HttpSession session, Long phienBanId, int soLuong) {
        if (soLuong < 1) {
            throw new NghiepVuException("Số lượng phải lớn hơn 0");
        }
        var pb = phienBanRepository.findByIdIn(List.of(phienBanId)).stream().findFirst()
                .orElseThrow(() -> new NghiepVuException("Phiên bản sản phẩm không tồn tại"));
        kiemTraConBan(pb);
        var k = khoa(session);
        var hienCo = hash().get(k, String.valueOf(phienBanId));
        var moi = (hienCo == null ? 0 : Integer.parseInt(hienCo)) + soLuong;
        if (moi > pb.getSoLuongTon()) {
            throw new NghiepVuException("Phiên bản này chỉ còn " + pb.getSoLuongTon() + " sản phẩm");
        }
        hash().put(k, String.valueOf(phienBanId), String.valueOf(moi));
        redis.expire(k, TTL);
    }

    /** "Them vao gio" tu the san pham: them 1 cai cua phien ban con hang re nhat. */
    public void themNhanh(HttpSession session, Long sanPhamId) {
        var pb = chonPhienBanMacDinh(sanPhamId);
        them(session, pb.getId(), 1);
    }

    private PhienBanSanPham chonPhienBanMacDinh(Long sanPhamId) {
        return phienBanRepository.findBySanPhamIdOrderByGiaAsc(sanPhamId).stream()
                .filter(p -> p.isDangBan() && p.getSoLuongTon() > 0)
                .min(Comparator.comparing(PhienBanSanPham::getGiaBan))
                .orElseThrow(() -> new NghiepVuException("Sản phẩm đã hết hàng"));
    }

    /** "Mua ngay": dat 1 cai phien ban re nhat rieng trong Session, KHONG dung toi gio hang. */
    public void muaNgay(HttpSession session, Long sanPhamId) {
        var pb = chonPhienBanMacDinh(sanPhamId);
        session.setAttribute(SESSION_KEY_MUA_NGAY, new TreeMap<>(Map.of(pb.getId(), 1)));
    }

    /** San pham dang "Mua ngay" (phienBanId -> soLuong), cung dang voi layGio(). Rong = khong co. */
    @SuppressWarnings("unchecked")
    public Map<Long, Integer> layMuaNgay(HttpSession session) {
        var muaNgay = (Map<Long, Integer>) session.getAttribute(SESSION_KEY_MUA_NGAY);
        return muaNgay == null ? Map.of() : muaNgay;
    }

    /** Dat so luong moi cho san pham "Mua ngay". Toi thieu 1, khong vuot ton. */
    public void capNhatMuaNgay(HttpSession session, Long phienBanId, int soLuong) {
        if (!layMuaNgay(session).containsKey(phienBanId) || soLuong < 1) {
            return;
        }
        var ton = phienBanRepository.findById(phienBanId).map(PhienBanSanPham::getSoLuongTon).orElse(0);
        if (soLuong > ton) {
            throw new NghiepVuException("Phiên bản này chỉ còn " + ton + " sản phẩm");
        }
        session.setAttribute(SESSION_KEY_MUA_NGAY, new TreeMap<>(Map.of(phienBanId, soLuong)));
    }

    public void xoaMuaNgay(HttpSession session) {
        session.removeAttribute(SESSION_KEY_MUA_NGAY);
    }

    /** Dat so luong moi cho 1 dong; <= 0 thi xoa dong. Khong vuot ton. */
    public void capNhat(HttpSession session, Long phienBanId, int soLuong) {
        var k = khoa(session);
        var field = String.valueOf(phienBanId);
        if (!hash().hasKey(k, field)) {
            return;
        }
        if (soLuong <= 0) {
            hash().delete(k, field);
            return;
        }
        var ton = phienBanRepository.findById(phienBanId).map(PhienBanSanPham::getSoLuongTon).orElse(0);
        if (soLuong > ton) {
            throw new NghiepVuException("Phiên bản này chỉ còn " + ton + " sản phẩm");
        }
        hash().put(k, field, String.valueOf(soLuong));
        redis.expire(k, TTL);
    }

    public void xoa(HttpSession session, Long phienBanId) {
        hash().delete(khoa(session), String.valueOf(phienBanId));
    }

    /** Dat hang xong / xoa tat ca: xoa key Redis cua gio va ma giam gia dang chon. */
    public void lamTrong(HttpSession session) {
        redis.delete(khoa(session));
        session.removeAttribute(SESSION_KEY_MA);
    }

    public List<DongGioHang> layDong(HttpSession session) {
        return taoDong(layGio(session));
    }

    public List<DongGioHang> taoDong(Map<Long, Integer> gio) {
        if (gio.isEmpty()) {
            return List.of();
        }
        var pbMap = phienBanRepository.findByIdIn(gio.keySet()).stream()
                .collect(Collectors.toMap(PhienBanSanPham::getId, Function.identity()));
        var sanPhamIds = pbMap.values().stream().map(pb -> pb.getSanPham().getId()).distinct().toList();
        var anhMap = noiDungRepository.findBySanPhamIdIn(sanPhamIds).stream()
                .filter(nd -> nd.anhDaiDien() != null)
                .collect(Collectors.toMap(SanPhamNoiDung::getSanPhamId, SanPhamNoiDung::anhDaiDien, (a, b) -> a));

        var dongs = new ArrayList<DongGioHang>();
        for (var e : gio.entrySet()) {
            var pb = pbMap.get(e.getKey());
            if (pb == null) {
                continue;
            }
            var sp = pb.getSanPham();
            dongs.add(new DongGioHang(
                    pb.getId(), sp.getId(), sp.getTenSanPham(), nhanPhienBan(pb), anhMap.get(sp.getId()),
                    pb.getGia(), pb.getGiaBan(), e.getValue(), pb.getSoLuongTon(),
                    pb.isDangBan() && sp.getTrangThai() == TrangThaiSanPham.DANG_BAN));
        }
        return dongs;
    }

    /** Nhan phien ban theo dinh dang seed: "Mau / RAM / Dung luong" (phu kien chi co mau). */
    public static String nhanPhienBan(PhienBanSanPham pb) {
        return Stream.of(pb.getMauSac(), pb.getRam(), pb.getDungLuong())
                .filter(Objects::nonNull)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining(" / "));
    }

    private void kiemTraConBan(PhienBanSanPham pb) {
        if (!pb.isDangBan() || pb.getSanPham().getTrangThai() != TrangThaiSanPham.DANG_BAN) {
            throw new NghiepVuException("Sản phẩm này hiện không còn kinh doanh");
        }
    }
}