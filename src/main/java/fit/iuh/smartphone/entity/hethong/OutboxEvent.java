package fit.iuh.smartphone.entity.hethong;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Su kien ghi CUNG transaction MariaDB (bang outbox_event). Worker xu ly sau khi commit
 * (gui email, ghi Mongo/Redis...) nen khong mat su kien neu Mongo/Redis loi.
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
