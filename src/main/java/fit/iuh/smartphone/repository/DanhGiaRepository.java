package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.DanhGia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface DanhGiaRepository extends JpaRepository<DanhGia, Long> {

    /** Danh gia cua cac dong don (de biet dong nao da danh gia). */
    List<DanhGia> findByChiTietDonHangIdIn(Collection<Long> chiTietDonHangIds);

    List<DanhGia> findByIdInOrderByIdAsc(Collection<Long> ids);
}
