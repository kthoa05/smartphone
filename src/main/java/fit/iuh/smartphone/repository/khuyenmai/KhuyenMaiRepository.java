package fit.iuh.smartphone.repository.khuyenmai;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import fit.iuh.smartphone.entity.khuyenmai.KhuyenMai;
import fit.iuh.smartphone.entity.khuyenmai.TrangThaiKhuyenMai;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface KhuyenMaiRepository extends JpaRepository<KhuyenMai, Long> {

    /** Danh sách khuyến mãi cho admin (đặc tả 2.4.4): tìm theo mã / tên, lọc trạng thái. */
    @Query("""
            SELECT k FROM KhuyenMai k
            WHERE (:q = '' OR LOWER(k.maKhuyenMai) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(k.tenKhuyenMai) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:trangThai IS NULL OR k.trangThai = :trangThai)
            """)
    Page<KhuyenMai> timChoAdmin(@Param("q") String q, @Param("trangThai") TrangThaiKhuyenMai trangThai, Pageable pageable);

    @EntityGraph(attributePaths = {"hangToiThieu", "sanPhamIds"})
    Optional<KhuyenMai> findByMaKhuyenMaiIgnoreCase(String maKhuyenMai);

    /** Mã đang chạy trong khoảng thời gian, còn lượt -> gợi ý trên trang đặt hàng. */
    @EntityGraph(attributePaths = {"hangToiThieu"})
    @Query("""
            SELECT k FROM KhuyenMai k
            WHERE k.trangThai = :trangThai AND k.ngayBatDau <= :now AND k.ngayKetThuc >= :now
              AND k.soLuotDaDung < k.soLuotToiDa
            ORDER BY k.id
            """)
    List<KhuyenMai> timDangChay(@Param("trangThai") TrangThaiKhuyenMai trangThai, @Param("now") LocalDateTime now);

    /** Tăng lượt dùng có điều kiện (atomic). Trả 0 = vừa hết lượt. */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE KhuyenMai k SET k.soLuotDaDung = k.soLuotDaDung + 1 WHERE k.id = :id AND k.soLuotDaDung < k.soLuotToiDa")
    int tangLuotDung(@Param("id") Long id);

    /** Hoàn lượt dùng khi hủy đơn. */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE KhuyenMai k SET k.soLuotDaDung = k.soLuotDaDung - 1 WHERE k.id = :id AND k.soLuotDaDung > 0")
    int hoanLuotDung(@Param("id") Long id);
    boolean existsByHangToiThieuId(Integer id);
}
