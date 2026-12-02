package fit.iuh.smartphone.repository.danhgia;

import fit.iuh.smartphone.entity.danhgia.DanhGiaMoRong;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;

/** Repository MongoDB cho phần mở rộng đánh giá (tag, ẩn danh, ảnh/video). */
public interface DanhGiaMoRongRepository extends MongoRepository<DanhGiaMoRong, String> {

    List<DanhGiaMoRong> findByDanhGiaIdIn(Collection<Long> danhGiaIds);
}
