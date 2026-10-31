package fit.iuh.smartphone.service;

import fit.iuh.smartphone.config.VectorJdbc;
import fit.iuh.smartphone.dto.SanPhamCardView;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Goi y san pham bang vector. Lay vector da luu de so khop ngay trong pgvector nen KHONG goi embedding moi lan xem
 * trang. Gia, ton va trang thai doc lai MariaDB. pgvector loi thi tra rong va tam nghi 1 phut de trang khong bi cham.
 */
@Service
@RequiredArgsConstructor
public class GoiYSanPhamService {

    private static final Logger log = LoggerFactory.getLogger(GoiYSanPhamService.class);
    /** Lay du hon so can hien thi vi co the bi loai do het hang / ngung ban. */
    private static final int HE_SO_LAY_THEM = 3;
    private static final long TAM_NGHI_MS = 60_000;

    private static final String SQL_TUONG_TU = """
            SELECT (v.metadata->>'productId')::bigint
            FROM vector_store v JOIN vector_store goc ON goc.id = ?
            WHERE v.id <> goc.id AND v.metadata->>'loai' = 'SAN_PHAM' AND v.metadata->>'nhom' = goc.metadata->>'nhom'
            ORDER BY v.embedding <=> goc.embedding
            LIMIT ?
            """;

    private final VectorJdbc vectorJdbc;
    private final CatalogService catalogService;
    private volatile long nghiDen = 0;

    /** San pham gan nghia nhat cung nhom (dien thoai / phu kien), da loc con ban va con hang. */
    public List<SanPhamCardView> tuongTu(Long sanPhamId, int soLuong) {
        if (System.currentTimeMillis() < nghiDen) {
            return List.of();
        }
        try {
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
