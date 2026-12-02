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

    /** Đơn của đúng khách (chống xem đơn người khác qua URL). */
    Optional<DonHang> findByMaDonHangAndKhachHangTaiKhoanId(String maDonHang, Long khachHangId);

    /** Khóa dòng đơn (SELECT ... FOR UPDATE): chống tranh chấp khi nhiều bên đổi trạng thái đơn. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DonHang d WHERE d.id = :id")
    Optional<DonHang> khoaTheoId(@Param("id") Long id);

    /** Đơn VNPay quá hạn thanh toán (index don_hang_index_9: trang_thai, han_thanh_toan). */
    @Query("""
            SELECT d.id FROM DonHang d
            WHERE d.trangThai = :trangThai AND d.phuongThucThanhToan = :phuongThuc
              AND d.trangThaiThanhToan = :trangThaiThanhToan AND d.hanThanhToan < :now
            """)
    List<Long> timDonQuaHan(@Param("trangThai") TrangThaiDonHang trangThai,
                            @Param("phuongThuc") PhuongThucThanhToan phuongThuc,
                            @Param("trangThaiThanhToan") TrangThaiThanhToan trangThaiThanhToan,
                            @Param("now") LocalDateTime now);

    /** Mã đơn lớn nhất theo tiền tố ngày (vd 'DH261029') để sinh số thứ tự tiếp theo. */
    @Query("SELECT MAX(d.maDonHang) FROM DonHang d WHERE d.maDonHang LIKE CONCAT(:tienTo, '%')")
    String timMaLonNhat(@Param("tienTo") String tienTo);

    long countByKhachHangTaiKhoanId(Long khachHangId);

    List<DonHang> findByKhachHangTaiKhoanId(Long khachHangId);

    /** Lịch sử đơn của khách, mới nhất trước (index don_hang_index_7: khach_hang_id, ngay_lap). */
    Page<DonHang> findByKhachHangTaiKhoanIdOrderByNgayLapDesc(Long khachHangId, Pageable pageable);

    /** Toàn bộ lịch sử đơn cho trang chi tiết khách hàng của admin. */
    List<DonHang> findAllByKhachHangTaiKhoanIdOrderByNgayLapDesc(Long khachHangId);

    Page<DonHang> findByKhachHangTaiKhoanIdAndTrangThaiOrderByNgayLapDesc(Long khachHangId, TrangThaiDonHang trangThai,
                                                                         Pageable pageable);

    @EntityGraph(attributePaths = {"khachHang", "khachHang.taiKhoan"})
    Page<DonHang> findAllByOrderByNgayLapDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"khachHang", "khachHang.taiKhoan"})
    Page<DonHang> findByTrangThaiOrderByNgayLapDesc(TrangThaiDonHang trangThai, Pageable pageable);

    long countByTrangThai(TrangThaiDonHang trangThai);

    /** Số đơn theo từng trạng thái của khách -> số trên các tab lọc. Mỗi phần tử: [TrangThaiDonHang, Long]. */
    @Query("SELECT d.trangThai, COUNT(d) FROM DonHang d WHERE d.khachHang.taiKhoanId = :khachHangId GROUP BY d.trangThai")
    List<Object[]> demTheoTrangThai(@Param("khachHangId") Long khachHangId);

    /** Số đơn (không tính đơn hủy) của khách. 0 = chưa có đơn đầu tiên. */
    long countByKhachHangTaiKhoanIdAndTrangThaiNot(Long khachHangId, TrangThaiDonHang trangThai);

    /** Số lần khách đã dùng 1 mã (không tính đơn hủy vì đã hoàn lượt). */
    long countByKhachHangTaiKhoanIdAndKhuyenMaiIdAndTrangThaiNot(Long khachHangId, Long khuyenMaiId,
                                                                   TrangThaiDonHang trangThai);

    /** Tổng chi tiêu của khách từ mốc :tu (tính theo ngay_giao): tong_thanh_toan - tong_tien_hoan. Không có đơn = 0. */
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

