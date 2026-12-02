package fit.iuh.smartphone.event.hethong;

import fit.iuh.smartphone.entity.hethong.AuditLog;
import fit.iuh.smartphone.repository.hethong.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;

/**
 * Ghi audit_log (MongoDB) SAU KHI MariaDB commit (CLAUDE.md mục 4: Maria trước, Mongo sau).
 * Mongo lỗi chỉ log lại, không làm hỏng thao tác của người dùng vì dữ liệu chính đã lưu ở Maria.
 */
@Component
@RequiredArgsConstructor
public class AuditLogListener {

    private static final Logger log = LoggerFactory.getLogger(AuditLogListener.class);

    private final AuditLogRepository auditLogRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void ghiAuditLog(AuditEvent e) {
        var doc = new AuditLog();
        doc.setActorId(e.actorId());
        doc.setActorRole(e.actorRole());
        doc.setAction(e.action());
        doc.setTargetType(e.targetType());
        doc.setTargetId(e.targetId());
        doc.setBefore(e.before());
        doc.setAfter(e.after());
        doc.setIp(e.ip());
        doc.setTs(Instant.now());
        try {
            auditLogRepository.save(doc);
        } catch (RuntimeException ex) {
            log.error("Khong ghi duoc audit_log {} {}#{}", e.action(), e.targetType(), e.targetId(), ex);
        }
    }
}
