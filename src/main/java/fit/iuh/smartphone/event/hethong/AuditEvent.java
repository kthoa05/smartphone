package fit.iuh.smartphone.event.hethong;

import java.util.Map;

/**
 * Sự kiện cần ghi audit_log. Phát ra TRONG transaction MariaDB; AuditLogListener chỉ ghi Mongo
 * sau khi transaction commit (rollback thì không ghi).
 */
public record AuditEvent(
        Long actorId,
        String actorRole,
        String action,
        String targetType,
        Long targetId,
        Map<String, Object> before,
        Map<String, Object> after,
        String ip
) {
}
