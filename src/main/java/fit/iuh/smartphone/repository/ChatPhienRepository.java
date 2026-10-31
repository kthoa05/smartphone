package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.ChatPhien;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChatPhienRepository extends MongoRepository<ChatPhien, String> {
}
