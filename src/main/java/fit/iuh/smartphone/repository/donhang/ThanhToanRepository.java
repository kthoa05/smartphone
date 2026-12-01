package fit.iuh.smartphone.repository.donhang;

import fit.iuh.smartphone.entity.donhang.ThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiGiaoDich;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ThanhToanRepository extends JpaRepository<ThanhToan, Long> {

    /** Tra theo vnp_TxnRef. */
    Optional<ThanhToan> findByMaThamChieu(String maThamChieu);

    /** Chi lay id don (khong nap entity) de khoa don truoc khi doc thanh_toan. */
    @Query("SELECT t.donHang.id FROM ThanhToan t WHERE t.maThamChieu = :ma")
    Optional<Long> timDonHangId(@Param("ma") String maThamChieu);

    long countByDonHangId(Long donHangId);

    List<ThanhToan> findByDonHangIdAndTrangThai(Long donHangId, TrangThaiGiaoDich trangThai);

    Optional<ThanhToan> findFirstByDonHangIdOrderByIdDesc(Long donHangId);
}
