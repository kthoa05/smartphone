package fit.iuh.smartphone.service;

import fit.iuh.smartphone.dto.DongGioHang;
import fit.iuh.smartphone.entity.PhienBanSanPham;
import fit.iuh.smartphone.entity.SanPhamNoiDung;
import fit.iuh.smartphone.entity.TrangThaiSanPham;
import fit.iuh.smartphone.repository.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.SanPhamNoiDungRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Gio hang luu trong Session (dac ta 2.2: khong luu CSDL), giu nguyen sau khi dang nhap.
 * Session chi chua phienBanId -> soLuong; gia & ton luon doc lai tu MariaDB khi hien thi / dat hang.
 */
@Service
@RequiredArgsConstructor
public class GioHangService {

    static final String SESSION_KEY = "GIO_HANG";

    private final PhienBanSanPhamRepository phienBanRepository;
    private final SanPhamNoiDungRepository noiDungRepository;

    @SuppressWarnings("unchecked")
    public Map<Long, Integer> layGio(HttpSession session) {
        var gio = (Map<Long, Integer>) session.getAttribute(SESSION_KEY);
        if (gio == null) {
            gio = new LinkedHashMap<>();
            session.setAttribute(SESSION_KEY, gio);
        }
        return gio;
    }

    public boolean trong(HttpSession session) {
        return layGio(session).isEmpty();
    }

    /** Them phien ban vao gio (cong don so luong). So luong khong vuot ton kho. */
    public void them(HttpSession session, Long phienBanId, int soLuong) {
        if (soLuong < 1) {
            throw new NghiepVuException("Số lượng phải lớn hơn 0");
        }
        var pb = phienBanRepository.findByIdIn(List.of(phienBanId)).stream().findFirst()
                .orElseThrow(() -> new NghiepVuException("Phiên bản sản phẩm không tồn tại"));
        kiemTraConBan(pb);
        var gio = layGio(session);
        var moi = gio.getOrDefault(phienBanId, 0) + soLuong;
        if (moi > pb.getSoLuongTon()) {
            throw new NghiepVuException("Phiên bản này chỉ còn " + pb.getSoLuongTon() + " sản phẩm");
        }
        gio.put(phienBanId, moi);
        session.setAttribute(SESSION_KEY, gio);
    }

    /**
     * "Mua ngay" tu the san pham: chua co trang chi tiet de chon phien ban nen tam lay
     * phien ban con hang re nhat. Tra ve phienBanId da them.
     */
    public Long muaNgay(HttpSession session, Long sanPhamId) {
        var pb = phienBanRepository.findBySanPhamIdOrderByGiaAsc(sanPhamId).stream()
                .filter(p -> p.isDangBan() && p.getSoLuongTon() > 0)
                .min(Comparator.comparing(PhienBanSanPham::getGiaBan))
                .orElseThrow(() -> new NghiepVuException("Sản phẩm đã hết hàng"));
        if (!layGio(session).containsKey(pb.getId())) {
            them(session, pb.getId(), 1);
        }
        return pb.getId();
    }

    /** Dat so luong moi cho 1 dong; <= 0 thi xoa dong. Khong vuot ton. */
    public void capNhat(HttpSession session, Long phienBanId, int soLuong) {
        var gio = layGio(session);
        if (!gio.containsKey(phienBanId)) {
            return;
        }
        if (soLuong <= 0) {
            gio.remove(phienBanId);
        } else {
            var ton = phienBanRepository.findById(phienBanId).map(PhienBanSanPham::getSoLuongTon).orElse(0);
            if (soLuong > ton) {
                throw new NghiepVuException("Phiên bản này chỉ còn " + ton + " sản phẩm");
            }
            gio.put(phienBanId, soLuong);
        }
        session.setAttribute(SESSION_KEY, gio);
    }

    public void xoa(HttpSession session, Long phienBanId) {
        var gio = layGio(session);
        gio.remove(phienBanId);
        session.setAttribute(SESSION_KEY, gio);
    }

    /** Dat hang xong: Session gio = null (dac ta 2.3.2). */
    public void lamTrong(HttpSession session) {
        session.removeAttribute(SESSION_KEY);
    }

    /** Gop gio Session voi gia/ton hien tai (MariaDB) + anh (MongoDB). Phien ban bi xoa khoi DB thi bo qua. */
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
