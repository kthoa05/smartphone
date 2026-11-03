package fit.iuh.smartphone.repository.doitra;

import fit.iuh.smartphone.entity.doitra.YeuCauHinhAnh;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface YeuCauHinhAnhRepository extends JpaRepository<YeuCauHinhAnh, Long> {

    List<YeuCauHinhAnh> findByYeuCauIdOrderByThuTuAsc(Long yeuCauId);
}
