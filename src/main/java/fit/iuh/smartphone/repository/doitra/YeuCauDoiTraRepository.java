package fit.iuh.smartphone.repository.doitra;

import fit.iuh.smartphone.entity.doitra.TrangThaiYeuCau;
import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface YeuCauDoiTraRepository extends JpaRepository<YeuCauDoiTra, Long> {

    /** Yêu cầu của đúng khách (chống xem yêu cầu người khác qua URL). */
    @EntityGraph(attributePaths = {"chiTietDonHang", "chiTietDonHang.donHang", "chiTietDonHang.phienBan",
            "chiTietDonHang.phienBan.sanPham", "phienBanMoi", "donHangThayThe"})
    Optional<YeuCauDoiTra> findByMaYeuCauAndKhachHangId(String maYeuCau, Long khachHangId);

    @EntityGraph(attributePaths = {"chiTietDonHang", "chiTietDonHang.donHang", "chiTietDonHang.phienBan",
            "chiTietDonHang.phienBan.sanPham", "phienBanMoi", "donHangThayThe"})
    Optional<YeuCauDoiTra> findByMaYeuCau(String maYeuCau);

    @EntityGraph(attributePaths = {"chiTietDonHang", "chiTietDonHang.donHang"})
    Page<YeuCauDoiTra> findByKhachHangIdOrderByNgayGuiDesc(Long khachHangId, Pageable pageable);

    @EntityGraph(attributePaths = {"chiTietDonHang", "chiTietDonHang.donHang", "chiTietDonHang.phienBan",
            "chiTietDonHang.phienBan.sanPham", "phienBanMoi"})
    Page<YeuCauDoiTra> findAllByOrderByNgayGuiDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"chiTietDonHang", "chiTietDonHang.donHang", "chiTietDonHang.phienBan",
            "chiTietDonHang.phienBan.sanPham", "phienBanMoi"})
    Page<YeuCauDoiTra> findByTrangThaiOrderByNgayGuiDesc(TrangThaiYeuCau trangThai, Pageable pageable);

    /** Yêu cầu của các dòng đơn (hiện trên lịch sử / chi tiết đơn). Mới nhất trước. */
    @EntityGraph(attributePaths = {"chiTietDonHang"})
    List<YeuCauDoiTra> findByChiTietDonHangIdInOrderByNgayGuiDesc(Collection<Long> chiTietDonHangIds);

    /** Tổng số lượng đã yêu cầu (không tính yêu cầu bị từ chối) của 1 dòng -> không vượt số lượng đã mua. */
    @Query("""
            SELECT COALESCE(SUM(y.soLuong), 0) FROM YeuCauDoiTra y
            WHERE y.chiTietDonHang.id = :chiTietId AND y.trangThai <> :tuChoi
            """)
    long tongSoLuongDaYeuCau(@Param("chiTietId") Long chiTietId, @Param("tuChoi") TrangThaiYeuCau tuChoi);

    /** Mã lớn nhất theo tiền tố ngày (vd 'YC261030') để sinh số thứ tự tiếp theo. */
    @Query("SELECT MAX(y.maYeuCau) FROM YeuCauDoiTra y WHERE y.maYeuCau LIKE CONCAT(:tienTo, '%')")
    String timMaLonNhat(@Param("tienTo") String tienTo);

    long countByKhachHangIdAndTrangThaiIn(Long khachHangId, Collection<TrangThaiYeuCau> trangThais);

    long countByTrangThai(TrangThaiYeuCau trangThai);

    /** Yêu cầu gửi trong khoảng [tu, den) -> thống kê đổi/trả (đặc tả 2.4.7): [loai, trangThai, ngayGui, soTienHoan]. */
    @Query("SELECT y.loai, y.trangThai, y.ngayGui, y.soTienHoan FROM YeuCauDoiTra y WHERE y.ngayGui >= :tu AND y.ngayGui < :den")
    List<Object[]> thongKeTrongKhoang(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);
}
