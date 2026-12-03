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
 * Nạp nội dung sản phẩm vào vector store: đọc MariaDB + MongoDB, ghép thành văn bản rồi nhúng.
 * KHÔNG đưa giá / tồn vào vector vì dễ cũ; giá luôn đọc lại MariaDB. Id vector cố định theo sản phẩm nên nạp lại
 * nhiều lần chỉ ghi đè, không sinh dòng trùng.
 */
@Service
@RequiredArgsConstructor
public class NoiDungVectorService {

    private static final Logger log = LoggerFactory.getLogger(NoiDungVectorService.class);
    /** Sự kiện outbox khi admin sửa / ẩn sản phẩm hoặc nội dung (ghi từ AdminCatalogService). */
    public static final String SAN_PHAM_THAY_DOI = "PRODUCT_CHANGED";
    /** Mỗi lần add() gửi tối đa 20 tài liệu cho Gemini embedding, tránh 1 request quá lớn. */
    private static final int SO_TAI_LIEU_MOI_LO = 20;
    /** Sự kiện outbox lỗi quá 5 lần thì job bỏ qua. */
    private static final int SO_LAN_THU_TOI_DA = 5;
    /** Mỗi lượt job xử lý tối đa 20 sự kiện. */
    private static final int SO_SU_KIEN_MOI_LUOT = 20;
    /** Mốc thời gian rất cũ: lấy mọi sự kiện, không lọc theo thời gian. */
    private static final LocalDateTime MOC_DAU = LocalDateTime.of(2000, 1, 1, 0, 0);

    private final SanPhamRepository sanPhamRepository;
    private final SanPhamNoiDungRepository noiDungRepository;
    private final VectorStore vectorStore;
    private final OutboxEventRepository outboxRepository;

    /**
     * Id vector của 1 sản phẩm. UUID sinh từ chuỗi "san-pham:{id}" nên cùng sản phẩm luôn ra cùng UUID:
     * nạp lại thì ghi đè, và GoiYSanPhamService tính ra được id vector từ id sản phẩm mà không cần tra bảng.
     */
    public static String idVector(Long sanPhamId) {
        return UUID.nameUUIDFromBytes(("san-pham:" + sanPhamId).getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** Id vector của 1 mục chính sách, cố định theo tiêu đề. */
    private static String idChinhSach(String tieuDe) {
        return UUID.nameUUIDFromBytes(("chinh-sach:" + tieuDe).getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** ai/chinh-sach.txt: mỗi mục cách nhau bằng ---, dòng đầu là tiêu đề. */
    private List<Document> docChinhSach() {
        try (var luong = new ClassPathResource("ai/chinh-sach.txt").getInputStream()) {
            var noiDung = new String(luong.readAllBytes(), StandardCharsets.UTF_8);
            // tách theo dòng chỉ có "---", mỗi mục thành 1 Document loai=CHINH_SACH
            return Arrays.stream(noiDung.split("(?m)^---$")).map(String::strip).filter(m -> !m.isEmpty()).map(muc -> {
                var tieuDe = muc.lines().findFirst().orElse("");
                return new Document(idChinhSach(tieuDe), muc, Map.<String, Object>of("loai", "CHINH_SACH", "tieuDe", tieuDe));
            }).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Khong doc duoc ai/chinh-sach.txt", e);
        }
    }

    /** Nhúng lại toàn bộ sản phẩm đang bán và chính sách, xóa vector sản phẩm đã ẩn. Trả về số sản phẩm đã nạp. */
    public int napLaiTatCa() {
        // 1. Sản phẩm đang bán (MariaDB) + nội dung mô tả / thông số (MongoDB), gom theo sanPhamId
        var dangBan = sanPhamRepository.findAllByTrangThai(TrangThaiSanPham.DANG_BAN);
        var noiDung = noiDungRepository.findBySanPhamIdIn(dangBan.stream().map(SanPham::getId).toList()).stream()
                .collect(Collectors.toMap(SanPhamNoiDung::getSanPhamId, Function.identity(), (a, b) -> a));

        // 2. Mỗi sản phẩm 1 Document, thêm các mục chính sách
        var taiLieu = new ArrayList<>(dangBan.stream().map(sp -> taoTaiLieu(sp, noiDung.get(sp.getId()))).toList());
        var soChinhSach = docChinhSach();
        taiLieu.addAll(soChinhSach);
        // 3. add() gọi Gemini embedding rồi ghi pgvector; id cố định nên trùng id là ghi đè. Chia lô 20 cái.
        for (var i = 0; i < taiLieu.size(); i += SO_TAI_LIEU_MOI_LO) {
            vectorStore.add(taiLieu.subList(i, Math.min(i + SO_TAI_LIEU_MOI_LO, taiLieu.size())));
        }

        // 4. Xóa vector của sản phẩm không còn bán để trợ lý và gợi ý không nhắc tới nó nữa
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

    /** Id các sự kiện PRODUCT_CHANGED chưa xử lý và chưa lỗi quá 5 lần (DongBoVectorJob gọi mỗi phút). */
    @Transactional(readOnly = true)
    public List<Long> timSuKienCanDongBo() {
        return outboxRepository.timCanGui(List.of(SAN_PHAM_THAY_DOI), MOC_DAU, SO_LAN_THU_TOI_DA,
                PageRequest.of(0, SO_SU_KIEN_MOI_LUOT));
    }

    /**
     * Nhúng lại 1 sản phẩm theo sự kiện outbox: đang bán thì ghi đè vector, không bán thì xóa. Khóa dòng outbox để
     * listener và job không xử lý trùng; lỗi thì ném ra để ghi số lần thử.
     */
    @Transactional
    public void xuLySuKien(Long suKienId) {
        var suKien = outboxRepository.khoaTheoId(suKienId).orElseThrow(); // SELECT ... FOR UPDATE
        if (suKien.getNgayXuLy() != null) {
            return; // listener hoặc job khác đã làm xong
        }
        var sanPhamId = suKien.getAggregateId();
        var sp = sanPhamRepository.findById(sanPhamId).orElse(null);
        if (sp != null && sp.getTrangThai() == TrangThaiSanPham.DANG_BAN) {
            var nd = noiDungRepository.findBySanPhamIdIn(List.of(sanPhamId)).stream().findFirst().orElse(null);
            vectorStore.add(List.of(taoTaiLieu(sp, nd)));      // nhúng lại, ghi đè vector cũ
        } else {
            vectorStore.delete(List.of(idVector(sanPhamId)));   // đã ẩn / không còn: xóa vector
        }
        suKien.setNgayXuLy(LocalDateTime.now()); // đánh dấu đã xử lý, commit cùng transaction
    }

    /** Tăng số lần thử của sự kiện bị lỗi; quá SO_LAN_THU_TOI_DA thì job không lấy nữa. */
    @Transactional
    public void ghiThatBai(Long suKienId) {
        outboxRepository.findById(suKienId).ifPresent(e -> e.setSoLanThu(e.getSoLanThu() + 1));
    }

    /**
     * Ghép 1 sản phẩm thành văn bản để nhúng: tên, hãng, danh mục, phân khúc (MariaDB) + mô tả, thông số, từ khóa
     * (MongoDB). Không có giá / tồn. Metadata dùng để lọc: loai, productId, hang, nhom (điện thoại / phụ kiện).
     */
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
        // Điện thoại có phan_loai; phụ kiện để NULL
        metadata.put("nhom", sp.getPhanLoai() != null ? "DIEN_THOAI" : "PHU_KIEN");
        // Document(id, nội dung để nhúng, metadata) -> 1 dòng trong bảng vector_store
        return new Document(idVector(sp.getId()), String.join("\n", dong), metadata);
    }

    /** {"pin": {"dungLuong": "5000mAh"}, "ketNoi": ["5G"]} -> "pin dungLuong 5000mAh; ketNoi 5G". */
    private static String phangThongSo(Map<String, Object> thongSo) {
        var kq = new ArrayList<String>();
        them(kq, "", thongSo);
        return String.join("; ", kq);
    }

    /** Đệ quy đi qua Map / List lồng nhau, ghép tên khóa cha làm tiền tố. */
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
