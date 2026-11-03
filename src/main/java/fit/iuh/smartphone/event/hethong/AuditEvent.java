package fit.iuh.smartphone.event.hethong;

import java.util.Map;

/**
 * Su kien can ghi audit_log. Phat ra TRONG transaction MariaDB; AuditLogListener chi ghi Mongo
 * sau khi transaction commit (rollback thi khong ghi).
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
