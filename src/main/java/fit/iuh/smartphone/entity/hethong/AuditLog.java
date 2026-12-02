package fit.iuh.smartphone.entity.hethong;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

/**
 * Nhật ký thao tác (MongoDB collection audit_log): ai, làm gì, trên đối tượng nào, giá trị trước/sau.
 * Chỉ ghi SAU KHI MariaDB commit (Mongo không rollback theo Maria). Đây là DOCUMENT Mongo - không lẫn với entity JPA.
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
