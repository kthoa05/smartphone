package fit.iuh.smartphone.repository.sanpham;

import fit.iuh.smartphone.entity.sanpham.SanPhamNoiDung;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/** Repository MongoDB cho noi dung san pham (mo ta, thong so, anh). */
public interface SanPhamNoiDungRepository extends MongoRepository<SanPhamNoiDung, String> {

    Optional<SanPhamNoiDung> findBySanPhamId(Long sanPhamId);

    List<SanPhamNoiDung> findBySanPhamIdIn(List<Long> sanPhamIds);
}
