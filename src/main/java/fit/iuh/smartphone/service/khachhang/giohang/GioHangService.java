package fit.iuh.smartphone.service.khachhang.giohang;

import fit.iuh.smartphone.dto.khachhang.giohang.DongGioHang;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.entity.sanpham.SanPhamNoiDung;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
    /** Cac dong KHONG tich chon o trang gio (de trong Session). Mac dinh moi dong deu duoc chon. */
    static final String SESSION_KEY_BO_CHON = "GIO_HANG_BO_CHON";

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

    /** So MAT HANG (dong khac nhau) trong gio, dung cho so do tren icon gio o header. */
    public int demMatHang(HttpSession session) {
        if (session == null) {
            return 0;
        }
        try {
            var n = hash().size(khoa(session));
            return n == null ? 0 : n.intValue();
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
        boKhoiBoChon(session, phienBanId); // vua them thi chon san de mua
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
            boKhoiBoChon(session, phienBanId);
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
        boKhoiBoChon(session, phienBanId);
    }

    /** Dat hang xong / xoa tat ca: xoa key Redis cua gio va ma giam gia dang chon. */
    public void lamTrong(HttpSession session) {
        redis.delete(khoa(session));
        session.removeAttribute(SESSION_KEY_MA);
        session.removeAttribute(SESSION_KEY_BO_CHON);
    }

    // =====================================================================
    //  TICH CHON SAN PHAM (kieu Shopee): chi cac dong da chon moi duoc tinh tien / dat hang.
    //  Luu "danh sach KHONG chon" nen san pham moi them vao gio mac dinh la dang duoc chon.
    // =====================================================================

    @SuppressWarnings("unchecked")
    private Set<Long> layBoChon(HttpSession session) {
        var boChon = (Set<Long>) session.getAttribute(SESSION_KEY_BO_CHON);
        return boChon == null ? new HashSet<>() : new HashSet<>(boChon);
    }

    private void luuBoChon(HttpSession session, Set<Long> boChon) {
        if (boChon.isEmpty()) {
            session.removeAttribute(SESSION_KEY_BO_CHON);
        } else {
            session.setAttribute(SESSION_KEY_BO_CHON, boChon);
        }
    }

    private void boKhoiBoChon(HttpSession session, Long phienBanId) {
        var boChon = layBoChon(session);
        if (boChon.remove(phienBanId)) {
            luuBoChon(session, boChon);
        }
    }

    /** Id cac dong dang duoc tich chon. */
    public Set<Long> layIdDaChon(HttpSession session) {
        var ids = new HashSet<>(layGio(session).keySet());
        ids.removeAll(layBoChon(session));
        return ids;
    }

    /** Gio hang chi gom cac dong da tich chon (phienBanId -> soLuong): dung de tinh tien va dat hang. */
    public Map<Long, Integer> layGioDaChon(HttpSession session) {
        var gio = layGio(session);
        gio.keySet().removeAll(layBoChon(session));
        return gio;
    }

    /** Tich / bo tich 1 dong. */
    public void datChon(HttpSession session, Long phienBanId, boolean chon) {
        var boChon = layBoChon(session);
        if (chon) {
            boChon.remove(phienBanId);
        } else {
            boChon.add(phienBanId);
        }
        luuBoChon(session, boChon);
    }

    /** "Chon tat ca" / bo chon tat ca. */
    public void chonTatCa(HttpSession session, boolean chon) {
        luuBoChon(session, chon ? new HashSet<>() : new HashSet<>(layGio(session).keySet()));
    }

    /**
     * Xoa cac dong DA CHON khoi gio (sau khi dat hang xong, hoac nut "Xoa muc da chon").
     * Cac dong khong chon van nam trong gio. Ma giam gia bi bo vi gio da doi.
     */
    public void xoaDaChon(HttpSession session) {
        var daChon = layGioDaChon(session).keySet();
        if (!daChon.isEmpty()) {
            hash().delete(khoa(session), daChon.stream().map(String::valueOf).toArray());
        }
        session.removeAttribute(SESSION_KEY_MA);
        var conLai = layGio(session).keySet();
        var boChon = layBoChon(session);
        boChon.retainAll(conLai);
        luuBoChon(session, boChon);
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