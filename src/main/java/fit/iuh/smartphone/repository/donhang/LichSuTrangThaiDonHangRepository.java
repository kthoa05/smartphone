package fit.iuh.smartphone.repository.donhang;

import fit.iuh.smartphone.entity.donhang.LichSuTrangThaiDonHang;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LichSuTrangThaiDonHangRepository extends JpaRepository<LichSuTrangThaiDonHang, Long> {

    /** Dòng thời gian trạng thái của 1 đơn (index: don_hang_id, thoi_gian). */
    List<LichSuTrangThaiDonHang> findByDonHangIdOrderByThoiGianAscIdAsc(Long donHangId);
}
