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

    /** Vector trung binh cua cac san pham vua xem, tim san pham gan nhat cung nhom va chua xem. %s: danh sach ? */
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
    private volatile long nghiDen = 0;

    /** Goi y theo cac san pham vua xem (tu tracking). Chua xem gi thi tra rong. */
    public List<SanPhamCardView> coTheThich(List<Long> vuaXem, int soLuong) {
        if (vuaXem.isEmpty() || System.currentTimeMillis() < nghiDen) {
            return List.of();
        }
        try {
            var cho = String.join(",", Collections.nCopies(vuaXem.size(), "?"));
            var thamSo = new ArrayList<Object>();
            vuaXem.forEach(id -> thamSo.add(UUID.fromString(NoiDungVectorService.idVector(id))));
            thamSo.add(soLuong * HE_SO_LAY_THEM);
            var ids = vectorJdbc.jdbc().queryForList(SQL_CO_THE_THICH.formatted(cho), Long.class, thamSo.toArray());
            return catalogService.theoDanhSachId(ids).stream()
                    .filter(the -> the.tongTon() > 0)
                    .limit(soLuong)
                    .toList();
        } catch (DataAccessException e) {
            log.warn("Khong doc duoc pgvector, tam an goi y: {}", e.getMessage());
            nghiDen = System.currentTimeMillis() + TAM_NGHI_MS;
            return List.of();
        }
    }

    /** Du phong khi chua co du lieu xem / pgvector loi: ban nhieu nhat app.goi-y.so-ngay-ban-chay ngay qua, con ban va con hang. */
    public List<SanPhamCardView> banChay(int soLuong) {
        var ids = chiTietRepository.timSanPhamBanChay(LocalDateTime.now().minusDays(props.getSoNgayBanChay()),
                TrangThaiDonHang.DA_HUY, PageRequest.of(0, soLuong * HE_SO_LAY_THEM));
        return catalogService.theoDanhSachId(ids).stream()
                .filter(the -> the.tongTon() > 0)
                .limit(soLuong)
                .toList();
    }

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
