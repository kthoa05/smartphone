package fit.iuh.smartphone.entity.hethong;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

/**
 * Nhat ky thao tac (MongoDB collection audit_log): ai, lam gi, tren doi tuong nao, gia tri truoc/sau.
 * Chi ghi SAU KHI MariaDB commit (Mongo khong rollback theo Maria). Day la DOCUMENT Mongo - khong lan voi entity JPA.
 */
@Document(collection = "audit_log")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    @Id
    private String id;

    private Long actorId;

    /** ADMIN | CUSTOMER */
    private String actorRole;

    /** vd PROFILE_UPDATE, ACCOUNT_LOCK, ORDER_STATUS_CHANGE... */
    private String action;

    /** vd TAI_KHOAN, DON_HANG... */
    private String targetType;

    private Long targetId;

    private Map<String, Object> before;

    private Map<String, Object> after;

    private String ip;

    private Instant ts;
}
