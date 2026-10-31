package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.ChiTietDonHang;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import fit.iuh.smartphone.entity.TrangThaiDonHang;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ChiTietDonHangRepository extends JpaRepository<ChiTietDonHang, Long> {

    /** Nap chi tiet cho ca 1 trang don trong 1 query (tranh N+1), kem phien ban + san pham. */
    @EntityGraph(attributePaths = {"phienBan", "phienBan.sanPham"})
    List<ChiTietDonHang> findByDonHangIdInOrderByIdAsc(Collection<Long> donHangIds);

    @Query("""
            SELECT c FROM ChiTietDonHang c
            WHERE c.donHang.khachHang.taiKhoanId = :khachHangId
              AND c.donHang.trangThai = :trangThai
              AND c.phienBan.sanPham.id = :sanPhamId
              AND NOT EXISTS (SELECT 1 FROM DanhGia d WHERE d.chiTietDonHangId = c.id)
            ORDER BY c.id
            """)
    List<ChiTietDonHang> timDongChoDanhGia(@Param("khachHangId") Long khachHangId,
                                           @Param("sanPhamId") Long sanPhamId,
                                           @Param("trangThai") TrangThaiDonHang trangThai);
}
