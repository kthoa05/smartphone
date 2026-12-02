package fit.iuh.smartphone.entity.hethong;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Sự kiện ghi CÙNG transaction MariaDB (bảng outbox_event). Worker xử lý sau khi commit
 * (gửi email, ghi Mongo/Redis...) nên không mất sự kiện nếu Mongo/Redis lỗi.
 */
@Entity
@Table(name = "outbox_event")
@Getter
@Setter
@NoArgsConstructor
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "aggregate_type", nullable = false, length = 40)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false)
    private Long aggregateId;

    @Column(name = "event_type", nullable = false, length = 60)
    private String eventType;

    @Column(name = "payload", nullable = false, columnDefinition = "json")
    private String payload;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_xu_ly")
    private LocalDateTime ngayXuLy;

    @Column(name = "so_lan_thu", nullable = false)
    private int soLanThu = 0;

    public OutboxEvent(String aggregateType, Long aggregateId, String eventType, String payload, LocalDateTime ngayTao) {
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.payload = payload;
        this.ngayTao = ngayTao;
    }
}
