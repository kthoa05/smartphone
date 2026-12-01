package fit.iuh.smartphone.repository.donhang;

import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.PhuongThucThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DonHangRepository extends JpaRepository<DonHang, Long> {

    Optional<DonHang> findByMaDonHang(String maDonHang);

    @EntityGraph(attributePaths = {"khachHang", "khachHang.taiKhoan", "khuyenMai"})
    @Query("SELECT d FROM DonHang d WHERE d.maDonHang = :maDonHang")
    Optional<DonHang> findWithKhachHangByMaDonHang(@Param("maDonHang") String maDonHang);

    /** Don cua dung khach (chong xem don nguoi khac qua URL). */
    Optional<DonHang> findByMaDonHangAndKhachHangTaiKhoanId(String maDonHang, Long khachHangId);

    /** Khoa dong don (SELECT ... FOR UPDATE): chong tranh chap khi nhieu ben doi trang thai don. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DonHang d WHERE d.id = :id")
    Optional<DonHang> khoaTheoId(@Param("id") Long id);

    /** Don VNPay qua han thanh toan (index don_hang_index_9: trang_thai, han_thanh_toan). */
    @Query("""
            SELECT d.id FROM DonHang d
            WHERE d.trangThai = :trangThai AND d.phuongThucThanhToan = :phuongThuc
              AND d.trangThaiThanhToan = :trangThaiThanhToan AND d.hanThanhToan < :now
            """)
    List<Long> timDonQuaHan(@Param("trangThai") TrangThaiDonHang trangThai,
                            @Param("phuongThuc") PhuongThucThanhToan phuongThuc,
                            @Param("trangThaiThanhToan") TrangThaiThanhToan trangThaiThanhToan,
                            @Param("now") LocalDateTime now);

    /** Ma don lon nhat theo tien to ngay (vd 'DH261029') de sinh so thu tu tiep theo. */
    @Query("SELECT MAX(d.maDonHang) FROM DonHang d WHERE d.maDonHang LIKE CONCAT(:tienTo, '%')")
    String timMaLonNhat(@Param("tienTo") String tienTo);

    long countByKhachHangTaiKhoanId(Long khachHangId);

    List<DonHang> findByKhachHangTaiKhoanId(Long khachHangId);

    /** Lich su don cua khach, moi nhat truoc (index don_hang_index_7: khach_hang_id, ngay_lap). */
    Page<DonHang> findByKhachHangTaiKhoanIdOrderByNgayLapDesc(Long khachHangId, Pageable pageable);

    /** Full order history for the admin customer detail page. */
    List<DonHang> findAllByKhachHangTaiKhoanIdOrderByNgayLapDesc(Long khachHangId);

    Page<DonHang> findByKhachHangTaiKhoanIdAndTrangThaiOrderByNgayLapDesc(Long khachHangId, TrangThaiDonHang trangThai,
                                                                         Pageable pageable);

    @EntityGraph(attributePaths = {"khachHang", "khachHang.taiKhoan"})
    Page<DonHang> findAllByOrderByNgayLapDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"khachHang", "khachHang.taiKhoan"})
    Page<DonHang> findByTrangThaiOrderByNgayLapDesc(TrangThaiDonHang trangThai, Pageable pageable);

    long countByTrangThai(TrangThaiDonHang trangThai);

    /** So don theo tung trang thai cua khach -> so tren cac tab loc. Moi phan tu: [TrangThaiDonHang, Long]. */
    @Query("SELECT d.trangThai, COUNT(d) FROM DonHang d WHERE d.khachHang.taiKhoanId = :khachHangId GROUP BY d.trangThai")
    List<Object[]> demTheoTrangThai(@Param("khachHangId") Long khachHangId);

    /** So don (khong tinh don huy) cua khach. 0 = chua co don dau tien. */
    long countByKhachHangTaiKhoanIdAndTrangThaiNot(Long khachHangId, TrangThaiDonHang trangThai);

    /** So lan khach da dung 1 ma (khong tinh don huy vi da hoan luot). */
    long countByKhachHangTaiKhoanIdAndKhuyenMaiIdAndTrangThaiNot(Long khachHangId, Long khuyenMaiId,
                                                                   TrangThaiDonHang trangThai);

    /** Tong chi tieu cua khach tu moc :tu (tinh theo ngay_giao): tong_thanh_toan - tong_tien_hoan. Khong co don = 0. */
    @Query("""
            SELECT COALESCE(SUM(d.tongThanhToan - d.tongTienHoan), 0) FROM DonHang d
            WHERE d.khachHang.taiKhoanId = :khachHangId AND d.trangThai = :trangThai
              AND d.trangThaiThanhToan <> :chuaThanhToan AND d.ngayGiao >= :tu
            """)
    BigDecimal tinhTongChiTieu(@Param("khachHangId") Long khachHangId,
                               @Param("trangThai") TrangThaiDonHang trangThai,
                               @Param("chuaThanhToan") TrangThaiThanhToan chuaThanhToan,
                               @Param("tu") LocalDateTime tu);
    boolean existsByKhuyenMaiId(Long id);
    List<DonHang> findByNgayLapGreaterThanEqualAndNgayLapLessThan(LocalDateTime tu, LocalDateTime den);
    List<DonHang> findByNgayGiaoGreaterThanEqualAndNgayGiaoLessThanAndTrangThaiAndTrangThaiThanhToanNot(
        LocalDateTime tu,LocalDateTime den,TrangThaiDonHang trangThai,TrangThaiThanhToan thanhToan);
    @EntityGraph(attributePaths={"khachHang","khachHang.taiKhoan"})
    @Query("""
       SELECT d FROM DonHang d WHERE
       (:trangThai IS NULL OR d.trangThai = :trangThai)
       AND d.ngayLap >= :tu AND d.ngayLap < :den
       AND (:q = '' OR LOWER(d.maDonHang) LIKE CONCAT('%', LOWER(:q), '%')
       OR LOWER(d.khachHang.taiKhoan.hoTen) LIKE CONCAT('%', LOWER(:q), '%')
       OR d.soDienThoaiNhan LIKE CONCAT('%', :q, '%'))
       ORDER BY d.ngayLap DESC, d.id DESC
    """)
    Page<DonHang> locDonHang(@Param("trangThai") TrangThaiDonHang trangThai,
         @Param("tu") LocalDateTime tu,@Param("den") LocalDateTime den,@Param("q") String q,Pageable pageable);
}

