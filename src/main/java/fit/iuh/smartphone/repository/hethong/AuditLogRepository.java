package fit.iuh.smartphone.repository.hethong;

import fit.iuh.smartphone.entity.hethong.AuditLog;
import org.springframework.data.mongodb.repository.MongoRepository;

/** Repository MongoDB cho nhat ky thao tac (audit_log). */
public interface AuditLogRepository extends MongoRepository<AuditLog, String> {
}
