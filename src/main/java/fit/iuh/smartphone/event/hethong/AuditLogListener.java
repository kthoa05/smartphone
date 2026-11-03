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
 * Ghi audit_log (MongoDB) SAU KHI MariaDB commit (CLAUDE.md muc 4: Maria truoc, Mongo sau).
 * Mongo loi chi log lai, khong lam hong thao tac cua nguoi dung vi du lieu chinh da luu o Maria.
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
