package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.ThuongHieu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ThuongHieuRepository extends JpaRepository<ThuongHieu, Integer> {

    List<ThuongHieu> findAllByOrderByTenThuongHieuAsc();
    boolean existsByTenThuongHieuIgnoreCaseAndIdNot(String ten, Integer id);
}
