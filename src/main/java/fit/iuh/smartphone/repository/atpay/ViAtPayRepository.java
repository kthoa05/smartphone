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

    /** Cộng tiền; chưa có ví thì tạo mới (1 câu lệnh, an toàn khi 2 yêu cầu cùng lúc). */
    @Modifying
    @Query(value = "INSERT INTO vi_at_pay (khach_hang_id, so_du, ngay_cap_nhat) VALUES (:khachHangId, :soTien, :now) "
            + "ON DUPLICATE KEY UPDATE so_du = so_du + :soTien, ngay_cap_nhat = :now", nativeQuery = true)
    int congSoDu(@Param("khachHangId") Long khachHangId, @Param("soTien") BigDecimal soTien,
                 @Param("now") LocalDateTime now);

    /** Trừ tiền có điều kiện (so_du >= soTien). Trả 0 nếu không đủ -> không bao giờ âm, chống đặt 2 đơn cùng lúc. */
    @Modifying
    @Query("UPDATE ViAtPay v SET v.soDu = v.soDu - :soTien, v.ngayCapNhat = :now "
            + "WHERE v.khachHangId = :khachHangId AND v.soDu >= :soTien")
    int truSoDu(@Param("khachHangId") Long khachHangId, @Param("soTien") BigDecimal soTien,
                @Param("now") LocalDateTime now);
}
