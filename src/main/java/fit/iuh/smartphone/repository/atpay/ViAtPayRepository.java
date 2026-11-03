package fit.iuh.smartphone.repository.atpay;

import fit.iuh.smartphone.entity.atpay.ViAtPay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

public interface ViAtPayRepository extends JpaRepository<ViAtPay, Long> {

    @Query("SELECT v.soDu FROM ViAtPay v WHERE v.khachHangId = :khachHangId")
    Optional<BigDecimal> laySoDu(@Param("khachHangId") Long khachHangId);

    /** Cong tien; chua co vi thi tao moi (1 cau lenh, an toan khi 2 yeu cau cung luc). */
    @Modifying
    @Query(value = "INSERT INTO vi_at_pay (khach_hang_id, so_du, ngay_cap_nhat) VALUES (:khachHangId, :soTien, :now) "
            + "ON DUPLICATE KEY UPDATE so_du = so_du + :soTien, ngay_cap_nhat = :now", nativeQuery = true)
    int congSoDu(@Param("khachHangId") Long khachHangId, @Param("soTien") BigDecimal soTien,
                 @Param("now") LocalDateTime now);

    /** Tru tien co dieu kien (so_du >= soTien). Tra 0 neu khong du -> khong bao gio am, chong dat 2 don cung luc. */
    @Modifying
    @Query("UPDATE ViAtPay v SET v.soDu = v.soDu - :soTien, v.ngayCapNhat = :now "
            + "WHERE v.khachHangId = :khachHangId AND v.soDu >= :soTien")
    int truSoDu(@Param("khachHangId") Long khachHangId, @Param("soTien") BigDecimal soTien,
                @Param("now") LocalDateTime now);
}
