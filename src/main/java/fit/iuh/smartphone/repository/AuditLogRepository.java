package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.AuditLog;
import org.springframework.data.mongodb.repository.MongoRepository;

/** Repository MongoDB cho nhat ky thao tac (audit_log). */
public interface AuditLogRepository extends MongoRepository<AuditLog, String> {
}
