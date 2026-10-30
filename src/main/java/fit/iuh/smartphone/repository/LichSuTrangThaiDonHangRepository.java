package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.LichSuTrangThaiDonHang;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LichSuTrangThaiDonHangRepository extends JpaRepository<LichSuTrangThaiDonHang, Long> {

    /** Dong thoi gian trang thai cua 1 don (index: don_hang_id, thoi_gian). */
    List<LichSuTrangThaiDonHang> findByDonHangIdOrderByThoiGianAscIdAsc(Long donHangId);
}
