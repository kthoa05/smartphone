package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.DiaChiGiaoHang;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiaChiGiaoHangRepository extends JpaRepository<DiaChiGiaoHang, Long> {

    List<DiaChiGiaoHang> findByKhachHangId(Long khachHangId);
}
