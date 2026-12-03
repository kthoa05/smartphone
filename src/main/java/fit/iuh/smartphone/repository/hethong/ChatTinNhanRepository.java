package fit.iuh.smartphone.repository.hethong;

import fit.iuh.smartphone.entity.hethong.ChatTinNhan;
import org.springframework.data.mongodb.repository.MongoRepository;

/** MongoDB chat_message. Chỉ dùng save. */
public interface ChatTinNhanRepository extends MongoRepository<ChatTinNhan, String> {
}
