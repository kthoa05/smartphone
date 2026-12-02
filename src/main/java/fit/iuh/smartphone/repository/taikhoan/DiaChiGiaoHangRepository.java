package fit.iuh.smartphone.repository.taikhoan;

import fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DiaChiGiaoHangRepository extends JpaRepository<DiaChiGiaoHang, Long> {

    List<DiaChiGiaoHang> findByKhachHangId(Long khachHangId);

    /** Địa chỉ mặc định trước. */
    List<DiaChiGiaoHang> findByKhachHangIdOrderByLaMacDinhDescIdAsc(Long khachHangId);

    Optional<DiaChiGiaoHang> findByIdAndKhachHangId(Long id, Long khachHangId);

    boolean existsByKhachHangId(Long khachHangId);

    long countByKhachHangId(Long khachHangId);

    /** Bỏ mặc định cũ TRƯỚC khi đặt mới: Hibernate chạy INSERT trước UPDATE nên sẽ vi phạm UNIQUE mac_dinh_key. */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE DiaChiGiaoHang d SET d.laMacDinh = false WHERE d.khachHangId = :khachHangId AND d.laMacDinh = true")
    int boMacDinh(@Param("khachHangId") Long khachHangId);

    /** Địa chỉ mặc định (mỗi khách tối đa 1 - UNIQUE mac_dinh_key). */
    Optional<DiaChiGiaoHang> findByKhachHangIdAndLaMacDinhTrue(Long khachHangId);
}
