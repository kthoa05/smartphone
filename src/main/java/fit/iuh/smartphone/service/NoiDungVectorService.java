package fit.iuh.smartphone.service;

import fit.iuh.smartphone.entity.SanPham;
import fit.iuh.smartphone.entity.SanPhamNoiDung;
import fit.iuh.smartphone.entity.TrangThaiSanPham;
import fit.iuh.smartphone.repository.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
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
    private static final int SO_TAI_LIEU_MOI_LO = 20;

    private final SanPhamRepository sanPhamRepository;
    private final SanPhamNoiDungRepository noiDungRepository;
    private final VectorStore vectorStore;

    /** Id vector cua 1 san pham. */
    public static String idVector(Long sanPhamId) {
        return UUID.nameUUIDFromBytes(("san-pham:" + sanPhamId).getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** Nhung lai toan bo san pham dang ban, xoa vector cua san pham da an. Tra ve so san pham da nap. */
    public int napLaiTatCa() {
        var dangBan = sanPhamRepository.findAllByTrangThai(TrangThaiSanPham.DANG_BAN);
        var noiDung = noiDungRepository.findBySanPhamIdIn(dangBan.stream().map(SanPham::getId).toList()).stream()
                .collect(Collectors.toMap(SanPhamNoiDung::getSanPhamId, Function.identity(), (a, b) -> a));

        var taiLieu = dangBan.stream().map(sp -> taoTaiLieu(sp, noiDung.get(sp.getId()))).toList();
        for (var i = 0; i < taiLieu.size(); i += SO_TAI_LIEU_MOI_LO) {
            vectorStore.add(taiLieu.subList(i, Math.min(i + SO_TAI_LIEU_MOI_LO, taiLieu.size())));
        }

        var daAn = sanPhamRepository.findAll().stream()
                .filter(sp -> sp.getTrangThai() != TrangThaiSanPham.DANG_BAN)
                .map(sp -> idVector(sp.getId())).toList();
        if (!daAn.isEmpty()) {
            vectorStore.delete(daAn);
        }
        log.info("Da nap {} san pham vao vector store, xoa {} san pham khong ban", taiLieu.size(), daAn.size());
        return taiLieu.size();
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
