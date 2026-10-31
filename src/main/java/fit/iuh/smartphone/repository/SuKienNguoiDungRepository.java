package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.SuKienNguoiDung;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SuKienNguoiDungRepository extends MongoRepository<SuKienNguoiDung, String> {
}
