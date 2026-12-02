package fit.iuh.smartphone.repository.atpay;

import fit.iuh.smartphone.entity.atpay.GiaoDichAtPay;
import fit.iuh.smartphone.entity.atpay.LoaiGiaoDichAtPay;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;

public interface GiaoDichAtPayRepository extends JpaRepository<GiaoDichAtPay, Long> {

    /** Lịch sử AT Pay của khách, lọc theo loại + khoảng thời gian [tu, den), mới nhất trước. */
    @Query(value = "SELECT g FROM GiaoDichAtPay g "
            + "LEFT JOIN FETCH g.yeuCauDoiTra y LEFT JOIN FETCH y.chiTietDonHang yct LEFT JOIN FETCH yct.donHang "
            + "LEFT JOIN FETCH g.donHang "
            + "WHERE g.khachHangId = :khachHangId AND g.loai IN :loais AND g.ngayTao >= :tu AND g.ngayTao < :den "
            + "ORDER BY g.ngayTao DESC, g.id DESC",
            countQuery = "SELECT COUNT(g) FROM GiaoDichAtPay g "
                    + "WHERE g.khachHangId = :khachHangId AND g.loai IN :loais AND g.ngayTao >= :tu AND g.ngayTao < :den")
    Page<GiaoDichAtPay> loc(@Param("khachHangId") Long khachHangId, @Param("loais") Collection<LoaiGiaoDichAtPay> loais,
                            @Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den, Pageable pageable);

    @Query("SELECT COALESCE(SUM(g.soTien), 0) FROM GiaoDichAtPay g WHERE g.khachHangId = :khachHangId AND g.loai = :loai")
    BigDecimal tongTheoLoai(@Param("khachHangId") Long khachHangId, @Param("loai") LoaiGiaoDichAtPay loai);

    long countByKhachHangId(Long khachHangId);

    boolean existsByYeuCauDoiTraIdAndLoai(Long yeuCauId, LoaiGiaoDichAtPay loai);

    boolean existsByDonHangIdAndLoai(Long donHangId, LoaiGiaoDichAtPay loai);
}
