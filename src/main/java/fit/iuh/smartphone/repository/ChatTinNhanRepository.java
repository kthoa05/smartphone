package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.ChatTinNhan;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChatTinNhanRepository extends MongoRepository<ChatTinNhan, String> {
}
