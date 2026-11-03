package fit.iuh.smartphone.event.hethong;

/** Phat ra TRONG transaction khi ghi 1 dong outbox_event; sau commit thi gui email ngay (khong cho job). */
public record OutboxDaGhiEvent(Long suKienId, String eventType) {
}
