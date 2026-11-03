package fit.iuh.smartphone.repository.donhang;

import fit.iuh.smartphone.entity.donhang.ThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiGiaoDich;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ThanhToanRepository extends JpaRepository<ThanhToan, Long> {

    List<ThanhToan> findByDonHangIdAndTrangThai(Long donHangId, TrangThaiGiaoDich trangThai);

    Optional<ThanhToan> findFirstByDonHangIdOrderByIdDesc(Long donHangId);
}
