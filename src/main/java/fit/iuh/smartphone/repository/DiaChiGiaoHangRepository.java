package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.DiaChiGiaoHang;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DiaChiGiaoHangRepository extends JpaRepository<DiaChiGiaoHang, Long> {

    List<DiaChiGiaoHang> findByKhachHangId(Long khachHangId);

    /** Dia chi mac dinh truoc. */
    List<DiaChiGiaoHang> findByKhachHangIdOrderByLaMacDinhDescIdAsc(Long khachHangId);

    Optional<DiaChiGiaoHang> findByIdAndKhachHangId(Long id, Long khachHangId);

    boolean existsByKhachHangId(Long khachHangId);

    /** Dia chi mac dinh (moi khach toi da 1 - UNIQUE mac_dinh_key). */
    Optional<DiaChiGiaoHang> findByKhachHangIdAndLaMacDinhTrue(Long khachHangId);
}
