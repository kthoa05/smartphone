package fit.iuh.smartphone.service.chung.ai;

import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.sanpham.SanPhamNoiDung;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import fit.iuh.smartphone.repository.hethong.OutboxEventRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.service.khachhang.sanpham.CatalogService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Nap noi dung san pham vao vector store: doc MariaDB + MongoDB, ghep thanh van ban roi nhung.
 * KHONG dua gia / ton vao vector vi de cu; gia luon doc lai MariaDB. Id vector co dinh theo san pham nen nap lai
 * nhieu lan chi ghi de, khong sinh dong trung.
 */
@Service
@RequiredArgsConstructor
public class NoiDungVectorService {

    private static final Logger log = LoggerFactory.getLogger(NoiDungVectorService.class);
    /** Su kien outbox khi admin sua / an san pham hoac noi dung (ghi tu AdminCatalogService). */
    public static final String SAN_PHAM_THAY_DOI = "PRODUCT_CHANGED";
    private static final int SO_TAI_LIEU_MOI_LO = 20;
    private static final int SO_LAN_THU_TOI_DA = 5;
    private static final int SO_SU_KIEN_MOI_LUOT = 20;
    private static final LocalDateTime MOC_DAU = LocalDateTime.of(2000, 1, 1, 0, 0);

    private final SanPhamRepository sanPhamRepository;
    private final SanPhamNoiDungRepository noiDungRepository;
    private final VectorStore vectorStore;
    private final OutboxEventRepository outboxRepository;

    /** Id vector cua 1 san pham. */
    public static String idVector(Long sanPhamId) {
        return UUID.nameUUIDFromBytes(("san-pham:" + sanPhamId).getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** Id vector cua 1 muc chinh sach, co dinh theo tieu de. */
    private static String idChinhSach(String tieuDe) {
        return UUID.nameUUIDFromBytes(("chinh-sach:" + tieuDe).getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** ai/chinh-sach.txt: moi muc cach nhau bang ---, dong dau la tieu de. */
    private List<Document> docChinhSach() {
        try (var luong = new ClassPathResource("ai/chinh-sach.txt").getInputStream()) {
            var noiDung = new String(luong.readAllBytes(), StandardCharsets.UTF_8);
            return Arrays.stream(noiDung.split("(?m)^---$")).map(String::strip).filter(m -> !m.isEmpty()).map(muc -> {
                var tieuDe = muc.lines().findFirst().orElse("");
                return new Document(idChinhSach(tieuDe), muc, Map.<String, Object>of("loai", "CHINH_SACH", "tieuDe", tieuDe));
            }).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Khong doc duoc ai/chinh-sach.txt", e);
        }
    }

    /** Nhung lai toan bo san pham dang ban va chinh sach, xoa vector san pham da an. Tra ve so san pham da nap. */
    public int napLaiTatCa() {
        var dangBan = sanPhamRepository.findAllByTrangThai(TrangThaiSanPham.DANG_BAN);
        var noiDung = noiDungRepository.findBySanPhamIdIn(dangBan.stream().map(SanPham::getId).toList()).stream()
                .collect(Collectors.toMap(SanPhamNoiDung::getSanPhamId, Function.identity(), (a, b) -> a));

        var taiLieu = new ArrayList<>(dangBan.stream().map(sp -> taoTaiLieu(sp, noiDung.get(sp.getId()))).toList());
        var soChinhSach = docChinhSach();
        taiLieu.addAll(soChinhSach);
        for (var i = 0; i < taiLieu.size(); i += SO_TAI_LIEU_MOI_LO) {
            vectorStore.add(taiLieu.subList(i, Math.min(i + SO_TAI_LIEU_MOI_LO, taiLieu.size())));
        }

        var daAn = sanPhamRepository.findAll().stream()
                .filter(sp -> sp.getTrangThai() != TrangThaiSanPham.DANG_BAN)
                .map(sp -> idVector(sp.getId())).toList();
        if (!daAn.isEmpty()) {
            vectorStore.delete(daAn);
        }
        log.info("Da nap {} san pham, {} chinh sach vao vector store, xoa {} san pham khong ban",
                dangBan.size(), soChinhSach.size(), daAn.size());
        return dangBan.size();
    }

    @Transactional(readOnly = true)
    public List<Long> timSuKienCanDongBo() {
        return outboxRepository.timCanGui(List.of(SAN_PHAM_THAY_DOI), MOC_DAU, SO_LAN_THU_TOI_DA,
                PageRequest.of(0, SO_SU_KIEN_MOI_LUOT));
    }

    /**
     * Nhung lai 1 san pham theo su kien outbox: dang ban thi ghi de vector, khong ban thi xoa. Khoa dong outbox de
     * listener va job khong xu ly trung; loi thi nem ra de ghi so lan thu.
     */
    @Transactional
    public void xuLySuKien(Long suKienId) {
        var suKien = outboxRepository.khoaTheoId(suKienId).orElseThrow();
        if (suKien.getNgayXuLy() != null) {
            return;
        }
        var sanPhamId = suKien.getAggregateId();
        var sp = sanPhamRepository.findById(sanPhamId).orElse(null);
        if (sp != null && sp.getTrangThai() == TrangThaiSanPham.DANG_BAN) {
            var nd = noiDungRepository.findBySanPhamIdIn(List.of(sanPhamId)).stream().findFirst().orElse(null);
            vectorStore.add(List.of(taoTaiLieu(sp, nd)));
        } else {
            vectorStore.delete(List.of(idVector(sanPhamId)));
        }
        suKien.setNgayXuLy(LocalDateTime.now());
    }

    @Transactional
    public void ghiThatBai(Long suKienId) {
        outboxRepository.findById(suKienId).ifPresent(e -> e.setSoLanThu(e.getSoLanThu() + 1));
    }

    private static Document taoTaiLieu(SanPham sp, SanPhamNoiDung nd) {
        var hang = sp.getThuongHieu() != null ? sp.getThuongHieu().getTenThuongHieu() : "";
        var danhMuc = sp.getDanhMuc() != null ? sp.getDanhMuc().getTenDanhMuc() : "";
        var phanLoai = sp.getPhanLoai() != null ? CatalogService.nhanPhanLoai(sp.getPhanLoai()) : "Phụ kiện";
        var dong = new ArrayList<String>();
        dong.add("Sản phẩm: " + sp.getTenSanPham());
        dong.add("Hãng: " + hang);
        dong.add("Danh mục: " + danhMuc);
        dong.add("Phân khúc: " + phanLoai);
        if (nd != null) {
            if (nd.getMoTa() != null) {
                dong.add("Mô tả: " + nd.getMoTa());
            }
            if (nd.getThongSoKyThuat() != null) {
                dong.add("Thông số: " + phangThongSo(nd.getThongSoKyThuat()));
            }
            if (nd.getTags() != null && !nd.getTags().isEmpty()) {
                dong.add("Từ khóa: " + String.join(", ", nd.getTags()));
            }
        }
        var metadata = new HashMap<String, Object>();
        metadata.put("loai", "SAN_PHAM");
        metadata.put("productId", sp.getId());
        metadata.put("hang", hang);
        // Dien thoai co phan_loai; phu kien de NULL
        metadata.put("nhom", sp.getPhanLoai() != null ? "DIEN_THOAI" : "PHU_KIEN");
        return new Document(idVector(sp.getId()), String.join("\n", dong), metadata);
    }

    /** {"pin": {"dungLuong": "5000mAh"}, "ketNoi": ["5G"]} -> "pin dungLuong 5000mAh; ketNoi 5G". */
    private static String phangThongSo(Map<String, Object> thongSo) {
        var kq = new ArrayList<String>();
        them(kq, "", thongSo);
        return String.join("; ", kq);
    }

    private static void them(List<String> kq, String tienTo, Object giaTri) {
        if (giaTri instanceof Map<?, ?> map) {
            map.forEach((k, v) -> them(kq, (tienTo + " " + k).trim(), v));
        } else if (giaTri instanceof Collection<?> ds) {
            kq.add(tienTo + " " + ds.stream().map(String::valueOf).collect(Collectors.joining(", ")));
        } else if (giaTri != null) {
            kq.add(tienTo + " " + giaTri);
        }
    }
}
