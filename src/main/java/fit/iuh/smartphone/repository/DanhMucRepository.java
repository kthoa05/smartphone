package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.DanhMuc;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DanhMucRepository extends JpaRepository<DanhMuc, Integer> {

    /** Danh muc goc dang hien thi (danh_muc_cha_id IS NULL). */
    List<DanhMuc> findByDanhMucChaIsNullAndHienThiTrueOrderByIdAsc();

    List<DanhMuc> findByHienThiTrueOrderByIdAsc();
    boolean existsByDanhMucChaId(Integer id);
}
