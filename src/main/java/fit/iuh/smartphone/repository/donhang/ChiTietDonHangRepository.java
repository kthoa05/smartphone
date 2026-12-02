package fit.iuh.smartphone.repository.donhang;

import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ChiTietDonHangRepository extends JpaRepository<ChiTietDonHang, Long> {

    /** Nạp chi tiết cho cả 1 trang đơn trong 1 query (tránh N+1), kèm phiên bản + sản phẩm. */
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
    boolean existsByPhienBanId(Long id);

    /** Id sản phẩm bán nhiều nhất theo số lượng từ mốc :tu, bỏ đơn đã hủy. */
    @Query("""
            SELECT c.phienBan.sanPham.id FROM ChiTietDonHang c
            WHERE c.donHang.ngayLap >= :tu AND c.donHang.trangThai <> :daHuy
            GROUP BY c.phienBan.sanPham.id
            ORDER BY SUM(c.soLuong) DESC
            """)
    List<Long> timSanPhamBanChay(@Param("tu") java.time.LocalDateTime tu, @Param("daHuy") TrangThaiDonHang daHuy,
                                 org.springframework.data.domain.Pageable pageable);
    @Query("""
        SELECT c.phienBan.sanPham.id, SUM(c.soLuong), SUM(c.thanhTien)
        FROM ChiTietDonHang c
        WHERE c.donHang.ngayGiao >= :tu AND c.donHang.ngayGiao < :den
          AND c.donHang.trangThai = :trangThai AND c.donHang.trangThaiThanhToan <> :chuaThanhToan
          AND (:danhMuc IS NULL OR c.phienBan.sanPham.danhMuc.id = :danhMuc)
          AND (:thuongHieu IS NULL OR c.phienBan.sanPham.thuongHieu.id = :thuongHieu)
        GROUP BY c.phienBan.sanPham.id
        ORDER BY SUM(c.soLuong) DESC, SUM(c.thanhTien) DESC
    """)
    List<Object[]> topSanPham(@Param("tu") java.time.LocalDateTime tu,@Param("den") java.time.LocalDateTime den,
        @Param("trangThai") TrangThaiDonHang trangThai,
        @Param("chuaThanhToan") TrangThaiThanhToan chuaThanhToan,
        @Param("danhMuc") Integer danhMuc,@Param("thuongHieu") Integer thuongHieu);
}
