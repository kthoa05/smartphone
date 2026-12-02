package fit.iuh.smartphone.repository.sanpham;

import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PhienBanSanPhamRepository extends JpaRepository<PhienBanSanPham, Long> {

    List<PhienBanSanPham> findBySanPhamIdOrderByGiaAsc(Long sanPhamId);
    List<PhienBanSanPham> findBySanPhamIdIn(Collection<Long> sanPhamIds);
    /** Nạp phiên bản kèm sản phẩm (tên, trạng thái) cho giỏ hàng / đặt hàng. */
    @EntityGraph(attributePaths = {"sanPham"})
    List<PhienBanSanPham> findByIdIn(Collection<Long> ids);

    /**
     * Giá cơ bản (min) + tổng tồn theo từng sản phẩm, chỉ tính phiên bản đang bán.
     * Dùng cho trang danh sách để hiện "giá từ ...".
     */
    @Query("""
            SELECT pb.sanPham.id AS sanPhamId,
                   MIN(pb.gia) AS giaMin,
                   MIN(COALESCE(pb.giaGiam, pb.gia)) AS giaBanMin,
                   SUM(pb.soLuongTon) AS tongTon
            FROM PhienBanSanPham pb
            WHERE pb.dangBan = true AND pb.sanPham.id IN :sanPhamIds
            GROUP BY pb.sanPham.id
            """)
    List<GiaCoBanProjection> timGiaCoBan(@Param("sanPhamIds") List<Long> sanPhamIds);

    /** Trừ tồn có điều kiện (atomic, chống bán vượt tồn khi 2 đơn đặt cùng lúc). Trả 0 = không đủ hàng. */
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE PhienBanSanPham p SET p.soLuongTon = p.soLuongTon - :soLuong, p.version = p.version + 1
            WHERE p.id = :id AND p.dangBan = true AND p.soLuongTon >= :soLuong
            """)
    int truTon(@Param("id") Long id, @Param("soLuong") int soLuong);

    /** Hoàn tồn khi hủy đơn. */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE PhienBanSanPham p SET p.soLuongTon = p.soLuongTon + :soLuong, p.version = p.version + 1 WHERE p.id = :id")
    int congTon(@Param("id") Long id, @Param("soLuong") int soLuong);
    @EntityGraph(attributePaths = {"sanPham"})
    List<PhienBanSanPham> findByDangBanTrueAndSanPhamTrangThai(TrangThaiSanPham trangThai);
    long countBySanPhamIdAndDangBanTrue(Long id);
    boolean existsBySkuAndIdNot(String sku,Long id);
}
