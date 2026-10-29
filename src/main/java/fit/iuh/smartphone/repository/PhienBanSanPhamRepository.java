package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.PhienBanSanPham;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PhienBanSanPhamRepository extends JpaRepository<PhienBanSanPham, Long> {

    List<PhienBanSanPham> findBySanPhamIdOrderByGiaAsc(Long sanPhamId);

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
}
