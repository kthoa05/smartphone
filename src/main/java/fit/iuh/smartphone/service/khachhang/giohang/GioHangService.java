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
 * Giỏ hàng lưu ở Redis (CSDL 2.2): key cart:{sessionId}, kiểu hash, field = phienBanId,
 * value = soLuong. Chỉ giữ id + số lượng; giá & tồn luôn đọc lại từ MariaDB khi hiển thị / đặt hàng.
 */
@Service
@RequiredArgsConstructor
public class GioHangService {

    static final String KEY_PREFIX = "cart:";
    static final Duration TTL = Duration.ofDays(1);
    /** Mã giảm giá khách đang chọn ở trang giỏ (để trong Session). */
    static final String SESSION_KEY_MA = "GIO_HANG_MA";
    /** Sản phẩm khách đang "Mua ngay" (để trong Session, tách khỏi giỏ hàng). */
    static final String SESSION_KEY_MUA_NGAY = "MUA_NGAY";
    /** Các dòng KHÔNG tích chọn ở trang giỏ (để trong Session). Mặc định mọi dòng đều được chọn. */
    static final String SESSION_KEY_BO_CHON = "GIO_HANG_BO_CHON";

    private final PhienBanSanPhamRepository phienBanRepository;
    private final SanPhamNoiDungRepository noiDungRepository;
    private final StringRedisTemplate redis;

    /** Khóa Redis của giỏ: "cart:" + id session (guest và khách đều có session nên đều có giỏ). */
    private static String khoa(HttpSession session) {
        return KEY_PREFIX + session.getId();
    }

    /** Thao tác kiểu Hash của Redis: 1 khóa chứa nhiều cặp field (phienBanId) -> value (số lượng). */
    private HashOperations<String, String, String> hash() {
        return redis.opsForHash();
    }

    /** Toàn bộ giỏ: HGETALL cart:{sessionId} -> Map phienBanId -> số lượng. Chỉ có id + số lượng, không có giá. */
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

    /** Giỏ có rỗng không (HLEN = 0, hoặc khóa đã hết hạn). */
    public boolean trong(HttpSession session) {
        var n = hash().size(khoa(session));
        return n == null || n == 0;
    }

    /** Số MẶT HÀNG (dòng khác nhau) trong giỏ, dùng cho số đỏ trên icon giỏ ở header. */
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

    /** Xóa giỏ theo id session (listener gọi khi session bị hủy). */
    public void xoaTheoSessionId(String sessionId) {
        try {
            redis.delete(KEY_PREFIX + sessionId);
        } catch (RuntimeException ignored) {
        }
    }

    /** Mã giảm giá khách đang chọn (lưu trong HttpSession, không phải Redis). */
    public String layMa(HttpSession session) {
        return (String) session.getAttribute(SESSION_KEY_MA);
    }

    /** Lưu mã giảm giá vào Session (viết hoa, bỏ khoảng trắng); mã rỗng thì xóa. */
    public void datMa(HttpSession session, String ma) {
        if (ma == null || ma.isBlank()) {
            session.removeAttribute(SESSION_KEY_MA);
        } else {
            session.setAttribute(SESSION_KEY_MA, ma.trim().toUpperCase());
        }
    }

    /** Bỏ mã giảm giá đang chọn. */
    public void boMa(HttpSession session) {
        session.removeAttribute(SESSION_KEY_MA);
    }

    /** Thêm phiên bản vào giỏ (cộng dồn số lượng). Số lượng không vượt tồn kho. */
    public void them(HttpSession session, Long phienBanId, int soLuong) {
        if (soLuong < 1) {
            throw new NghiepVuException("Số lượng phải lớn hơn 0");
        }
        var pb = phienBanRepository.findByIdIn(List.of(phienBanId)).stream().findFirst()
                .orElseThrow(() -> new NghiepVuException("Phiên bản sản phẩm không tồn tại"));
        kiemTraConBan(pb);
        var k = khoa(session);
        // Đọc số lượng đang có (HGET), cộng thêm, không cho vượt tồn kho trong MariaDB, rồi ghi lại (HSET) + gia hạn 1 ngày.
        var hienCo = hash().get(k, String.valueOf(phienBanId));
        var moi = (hienCo == null ? 0 : Integer.parseInt(hienCo)) + soLuong;
        if (moi > pb.getSoLuongTon()) {
            throw new NghiepVuException("Phiên bản này chỉ còn " + pb.getSoLuongTon() + " sản phẩm");
        }
        hash().put(k, String.valueOf(phienBanId), String.valueOf(moi));
        redis.expire(k, TTL);
        boKhoiBoChon(session, phienBanId); // vừa thêm thì chọn sẵn để mua
    }

    /** "Thêm vào giỏ" từ thẻ sản phẩm: thêm 1 cái của phiên bản còn hàng rẻ nhất. */
    public void themNhanh(HttpSession session, Long sanPhamId) {
        var pb = chonPhienBanMacDinh(sanPhamId);
        them(session, pb.getId(), 1);
    }

    /** Phiên bản mặc định của 1 sản phẩm: phiên bản đang bán, còn hàng, giá bán thấp nhất. Không có thì báo hết hàng. */
    private PhienBanSanPham chonPhienBanMacDinh(Long sanPhamId) {
        return phienBanRepository.findBySanPhamIdOrderByGiaAsc(sanPhamId).stream()
                .filter(p -> p.isDangBan() && p.getSoLuongTon() > 0)
                .min(Comparator.comparing(PhienBanSanPham::getGiaBan))
                .orElseThrow(() -> new NghiepVuException("Sản phẩm đã hết hàng"));
    }

    /** "Mua ngay": đặt 1 cái phiên bản rẻ nhất riêng trong Session, KHÔNG đụng tới giỏ hàng. */
    public void muaNgay(HttpSession session, Long sanPhamId) {
        var pb = chonPhienBanMacDinh(sanPhamId);
        session.setAttribute(SESSION_KEY_MUA_NGAY, new TreeMap<>(Map.of(pb.getId(), 1)));
    }

    /** Sản phẩm đang "Mua ngay" (phienBanId -> soLuong), cùng dạng với layGio(). Rỗng = không có. */
    @SuppressWarnings("unchecked")
    public Map<Long, Integer> layMuaNgay(HttpSession session) {
        var muaNgay = (Map<Long, Integer>) session.getAttribute(SESSION_KEY_MUA_NGAY);
        return muaNgay == null ? Map.of() : muaNgay;
    }

    /** Đặt số lượng mới cho sản phẩm "Mua ngay". Tối thiểu 1, không vượt tồn. */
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

    /** Xóa sản phẩm "Mua ngay" khỏi Session (sau khi đặt hàng xong). */
    public void xoaMuaNgay(HttpSession session) {
        session.removeAttribute(SESSION_KEY_MUA_NGAY);
    }

    /** Đặt số lượng mới cho 1 dòng; <= 0 thì xóa dòng. Không vượt tồn. */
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

    /** Xóa 1 dòng khỏi giỏ (HDEL trên Redis) và khỏi danh sách bỏ chọn. */
    public void xoa(HttpSession session, Long phienBanId) {
        hash().delete(khoa(session), String.valueOf(phienBanId));
        boKhoiBoChon(session, phienBanId);
    }

    /** Đặt hàng xong / xóa tất cả: xóa key Redis của giỏ và mã giảm giá đang chọn. */
    public void lamTrong(HttpSession session) {
        redis.delete(khoa(session));
        session.removeAttribute(SESSION_KEY_MA);
        session.removeAttribute(SESSION_KEY_BO_CHON);
    }

    // =====================================================================
    //  TÍCH CHỌN SẢN PHẨM (kiểu Shopee): chỉ các dòng đã chọn mới được tính tiền / đặt hàng.
    //  Lưu "danh sách KHÔNG chọn" nên sản phẩm mới thêm vào giỏ mặc định là đang được chọn.
    // =====================================================================

    /** Danh sách id các dòng KHÔNG tích chọn (lưu trong Session). Trả về bản sao để sửa thoải mái. */
    @SuppressWarnings("unchecked")
    private Set<Long> layBoChon(HttpSession session) {
        var boChon = (Set<Long>) session.getAttribute(SESSION_KEY_BO_CHON);
        return boChon == null ? new HashSet<>() : new HashSet<>(boChon);
    }

    /** Ghi lại danh sách bỏ chọn vào Session; rỗng thì xóa hẳn thuộc tính. */
    private void luuBoChon(HttpSession session, Set<Long> boChon) {
        if (boChon.isEmpty()) {
            session.removeAttribute(SESSION_KEY_BO_CHON);
        } else {
            session.setAttribute(SESSION_KEY_BO_CHON, boChon);
        }
    }

    /** Đưa 1 dòng ra khỏi danh sách bỏ chọn, tức là dòng đó trở thành ĐANG ĐƯỢC CHỌN. */
    private void boKhoiBoChon(HttpSession session, Long phienBanId) {
        var boChon = layBoChon(session);
        if (boChon.remove(phienBanId)) {
            luuBoChon(session, boChon);
        }
    }

    /** Id các dòng đang được tích chọn. */
    public Set<Long> layIdDaChon(HttpSession session) {
        var ids = new HashSet<>(layGio(session).keySet());
        ids.removeAll(layBoChon(session));
        return ids;
    }

    /** Giỏ hàng chỉ gồm các dòng đã tích chọn (phienBanId -> soLuong): dùng để tính tiền và đặt hàng. */
    public Map<Long, Integer> layGioDaChon(HttpSession session) {
        var gio = layGio(session);
        gio.keySet().removeAll(layBoChon(session));
        return gio;
    }

    /** Tích / bỏ tích 1 dòng. */
    public void datChon(HttpSession session, Long phienBanId, boolean chon) {
        var boChon = layBoChon(session);
        if (chon) {
            boChon.remove(phienBanId);
        } else {
            boChon.add(phienBanId);
        }
        luuBoChon(session, boChon);
    }

    /** "Chọn tất cả" / bỏ chọn tất cả. */
    public void chonTatCa(HttpSession session, boolean chon) {
        luuBoChon(session, chon ? new HashSet<>() : new HashSet<>(layGio(session).keySet()));
    }

    /**
     * Xóa các dòng ĐÃ CHỌN khỏi giỏ (sau khi đặt hàng xong, hoặc nút "Xóa mục đã chọn").
     * Các dòng không chọn vẫn nằm trong giỏ. Mã giảm giá bị bỏ vì giỏ đã đổi.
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

    /** Các dòng giỏ đầy đủ thông tin để hiện trang giỏ (= taoDong trên toàn bộ giỏ). */
    public List<DongGioHang> layDong(HttpSession session) {
        return taoDong(layGio(session));
    }

    /**
     * Biến Map phienBanId -> số lượng thành các dòng có đủ thông tin: tên, nhãn phiên bản, ảnh, giá, tồn, còn bán.
     * Giá và tồn đọc từ MariaDB (1 truy vấn cho cả giỏ), ảnh đọc từ MongoDB (1 truy vấn) -> không bị N+1.
     * Phiên bản không còn trong DB thì bỏ qua dòng đó.
     */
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

    /** Nhãn phiên bản theo định dạng seed: "Màu / RAM / Dung lượng" (phụ kiện chỉ có màu). */
    public static String nhanPhienBan(PhienBanSanPham pb) {
        return Stream.of(pb.getMauSac(), pb.getRam(), pb.getDungLuong())
                .filter(Objects::nonNull)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining(" / "));
    }

    /** Chỉ cho thêm vào giỏ khi phiên bản đang bán VÀ sản phẩm đang ở trạng thái DANG_BAN (không phải NHAP / DA_AN). */
    private void kiemTraConBan(PhienBanSanPham pb) {
        if (!pb.isDangBan() || pb.getSanPham().getTrangThai() != TrangThaiSanPham.DANG_BAN) {
            throw new NghiepVuException("Sản phẩm này hiện không còn kinh doanh");
        }
    }
}