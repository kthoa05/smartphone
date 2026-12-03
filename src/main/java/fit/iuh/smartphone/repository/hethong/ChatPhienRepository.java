package fit.iuh.smartphone.repository.hethong;

import fit.iuh.smartphone.entity.hethong.ChatPhien;
import org.springframework.data.mongodb.repository.MongoRepository;

/** MongoDB chat_session. Chỉ dùng CRUD có sẵn của MongoRepository (findById, save). */
public interface ChatPhienRepository extends MongoRepository<ChatPhien, String> {
}
