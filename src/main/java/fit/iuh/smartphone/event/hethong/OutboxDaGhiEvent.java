package fit.iuh.smartphone.event.hethong;

/** Phát ra TRONG transaction khi ghi 1 dòng outbox_event; sau commit thì gửi email ngay (không chờ job). */
public record OutboxDaGhiEvent(Long suKienId, String eventType) {
}
