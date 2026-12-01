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

    /** Yeu cau cua dung khach (chong xem yeu cau nguoi khac qua URL). */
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

    /** Yeu cau cua cac dong don (hien tren lich su / chi tiet don). Moi nhat truoc. */
    @EntityGraph(attributePaths = {"chiTietDonHang"})
    List<YeuCauDoiTra> findByChiTietDonHangIdInOrderByNgayGuiDesc(Collection<Long> chiTietDonHangIds);

    /** Tong so luong da yeu cau (khong tinh yeu cau bi tu choi) cua 1 dong -> khong vuot so luong da mua. */
    @Query("""
            SELECT COALESCE(SUM(y.soLuong), 0) FROM YeuCauDoiTra y
            WHERE y.chiTietDonHang.id = :chiTietId AND y.trangThai <> :tuChoi
            """)
    long tongSoLuongDaYeuCau(@Param("chiTietId") Long chiTietId, @Param("tuChoi") TrangThaiYeuCau tuChoi);

    /** Ma lon nhat theo tien to ngay (vd 'YC261030') de sinh so thu tu tiep theo. */
    @Query("SELECT MAX(y.maYeuCau) FROM YeuCauDoiTra y WHERE y.maYeuCau LIKE CONCAT(:tienTo, '%')")
    String timMaLonNhat(@Param("tienTo") String tienTo);

    long countByKhachHangIdAndTrangThaiIn(Long khachHangId, Collection<TrangThaiYeuCau> trangThais);

    long countByTrangThai(TrangThaiYeuCau trangThai);

    /** Yeu cau gui trong khoang [tu, den) -> thong ke doi/tra (dac ta 2.4.7): [loai, trangThai, ngayGui, soTienHoan]. */
    @Query("SELECT y.loai, y.trangThai, y.ngayGui, y.soTienHoan FROM YeuCauDoiTra y WHERE y.ngayGui >= :tu AND y.ngayGui < :den")
    List<Object[]> thongKeTrongKhoang(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);
}
