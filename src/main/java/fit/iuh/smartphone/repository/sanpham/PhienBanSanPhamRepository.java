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
    /** Nap phien ban kem san pham (ten, trang thai) cho gio hang / dat hang. */
    @EntityGraph(attributePaths = {"sanPham"})
    List<PhienBanSanPham> findByIdIn(Collection<Long> ids);

    /**
     * Gia co ban (min) + tong ton theo tung san pham, chi tinh phien ban dang ban.
     * Dung cho trang danh sach de hien "gia tu ...".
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

    /** Tru ton co dieu kien (atomic, chong ban vuot ton khi 2 don dat cung luc). Tra 0 = khong du hang. */
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE PhienBanSanPham p SET p.soLuongTon = p.soLuongTon - :soLuong, p.version = p.version + 1
            WHERE p.id = :id AND p.dangBan = true AND p.soLuongTon >= :soLuong
            """)
    int truTon(@Param("id") Long id, @Param("soLuong") int soLuong);

    /** Hoan ton khi huy don. */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE PhienBanSanPham p SET p.soLuongTon = p.soLuongTon + :soLuong, p.version = p.version + 1 WHERE p.id = :id")
    int congTon(@Param("id") Long id, @Param("soLuong") int soLuong);
    @EntityGraph(attributePaths = {"sanPham"})
    List<PhienBanSanPham> findByDangBanTrueAndSanPhamTrangThai(TrangThaiSanPham trangThai);
    long countBySanPhamIdAndDangBanTrue(Long id);
    boolean existsBySkuAndIdNot(String sku,Long id);
}
