package fit.iuh.smartphone.service.khachhang.sanpham;

import fit.iuh.smartphone.config.ai.VectorJdbc;
import fit.iuh.smartphone.config.hethong.GoiYProperties;
import fit.iuh.smartphone.dto.khachhang.sanpham.SanPhamCardView;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.service.chung.ai.NoiDungVectorService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Gợi ý sản phẩm bằng vector. Lấy vector đã lưu để so khớp ngay trong pgvector nên KHÔNG gọi embedding mỗi lần xem
 * trang. Giá, tồn và trạng thái đọc lại MariaDB. pgvector lỗi thì trả rỗng và tạm nghỉ 1 phút để trang không bị chậm.
 */
@Service
@RequiredArgsConstructor
public class GoiYSanPhamService {

    private static final Logger log = LoggerFactory.getLogger(GoiYSanPhamService.class);
    /** Lấy dư hơn số cần hiển thị vì có thể bị loại do hết hàng / ngừng bán. */
    private static final int HE_SO_LAY_THEM = 3;
    private static final long TAM_NGHI_MS = 60_000;

    /**
     * Sản phẩm tương tự: JOIN vector_store với chính nó để lấy vector gốc, rồi xếp các sản phẩm khác cùng nhóm theo
     * khoảng cách cosine ({@code <=>}, càng nhỏ càng giống). Tham số: id vector gốc, số dòng.
     */
    private static final String SQL_TUONG_TU = """
            SELECT (v.metadata->>'productId')::bigint
            FROM vector_store v JOIN vector_store goc ON goc.id = ?
            WHERE v.id <> goc.id AND v.metadata->>'loai' = 'SAN_PHAM' AND v.metadata->>'nhom' = goc.metadata->>'nhom'
            ORDER BY v.embedding <=> goc.embedding
            LIMIT ?
            """;

    /** Vector trung bình của các sản phẩm vừa xem, tìm sản phẩm gần nhất cùng nhóm và chưa xem. %s: danh sách ? */
    private static final String SQL_CO_THE_THICH = """
            WITH da_xem AS (SELECT id, embedding, metadata->>'nhom' AS nhom FROM vector_store WHERE id IN (%s)),
                 goc AS (SELECT avg(embedding) AS embedding FROM da_xem)
            SELECT (v.metadata->>'productId')::bigint
            FROM vector_store v, goc
            WHERE v.metadata->>'loai' = 'SAN_PHAM' AND v.id NOT IN (SELECT id FROM da_xem)
              AND v.metadata->>'nhom' IN (SELECT nhom FROM da_xem)
            ORDER BY v.embedding <=> goc.embedding
            LIMIT ?
            """;

    private final VectorJdbc vectorJdbc;
    private final CatalogService catalogService;
    private final ChiTietDonHangRepository chiTietRepository;
    private final GoiYProperties props;
    /** Mốc (ms) tạm không gọi pgvector sau khi lỗi. volatile vì nhiều request (luồng) cùng đọc / ghi. */
    private volatile long nghiDen = 0;

    /** Gợi ý theo các sản phẩm vừa xem (từ tracking). Chưa xem gì thì trả rỗng. */
    public List<SanPhamCardView> coTheThich(List<Long> vuaXem, int soLuong) {
        if (vuaXem.isEmpty() || System.currentTimeMillis() < nghiDen) {
            return List.of();
        }
        try {
            // IN (?, ?, ...) đủ số dấu ? theo số sản phẩm đã xem; giá trị vẫn truyền bằng tham số, không ghép chuỗi
            var cho = String.join(",", Collections.nCopies(vuaXem.size(), "?"));
            var thamSo = new ArrayList<Object>();
            vuaXem.forEach(id -> thamSo.add(UUID.fromString(NoiDungVectorService.idVector(id)))); // id sp -> id vector
            thamSo.add(soLuong * HE_SO_LAY_THEM);
            var ids = vectorJdbc.jdbc().queryForList(SQL_CO_THE_THICH.formatted(cho), Long.class, thamSo.toArray());
            // pgvector chỉ cho thứ tự; giá, tồn, trạng thái đọc lại MariaDB rồi bỏ máy hết hàng
            return catalogService.theoDanhSachId(ids).stream()
                    .filter(the -> the.tongTon() > 0)
                    .limit(soLuong)
                    .toList();
        } catch (DataAccessException e) {
            log.warn("Khong doc duoc pgvector, tam an goi y: {}", e.getMessage());
            nghiDen = System.currentTimeMillis() + TAM_NGHI_MS; // nghỉ 1 phút, HomeController sẽ dùng banChay()
            return List.of();
        }
    }

    /** Dự phòng khi chưa có dữ liệu xem / pgvector lỗi: bán nhiều nhất app.goi-y.so-ngay-ban-chay ngày qua, còn bán và còn hàng. */
    public List<SanPhamCardView> banChay(int soLuong) {
        var ids = chiTietRepository.timSanPhamBanChay(LocalDateTime.now().minusDays(props.getSoNgayBanChay()),
                TrangThaiDonHang.DA_HUY, PageRequest.of(0, soLuong * HE_SO_LAY_THEM));
        return catalogService.theoDanhSachId(ids).stream()
                .filter(the -> the.tongTon() > 0)
                .limit(soLuong)
                .toList();
    }

    /** Sản phẩm gần nghĩa nhất cùng nhóm (điện thoại / phụ kiện), đã lọc còn bán và còn hàng. */
    public List<SanPhamCardView> tuongTu(Long sanPhamId, int soLuong) {
        if (System.currentTimeMillis() < nghiDen) {
            return List.of();
        }
        try {
            // Không gọi Gemini: dùng vector đã lưu của sản phẩm đang xem làm gốc
            var ids = vectorJdbc.jdbc().queryForList(SQL_TUONG_TU, Long.class,
                    UUID.fromString(NoiDungVectorService.idVector(sanPhamId)), soLuong * HE_SO_LAY_THEM);
            return catalogService.theoDanhSachId(ids).stream()
                    .filter(the -> the.tongTon() > 0)
                    .limit(soLuong)
                    .toList();
        } catch (DataAccessException e) {
            log.warn("Khong doc duoc pgvector, tam an san pham tuong tu: {}", e.getMessage());
            nghiDen = System.currentTimeMillis() + TAM_NGHI_MS;
            return List.of();
        }
    }
}
