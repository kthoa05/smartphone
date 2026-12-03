package fit.iuh.smartphone.event.email;

import fit.iuh.smartphone.event.hethong.OutboxDaGhiEvent;
import fit.iuh.smartphone.service.chung.email.GuiEmailService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Gửi email ngay SAU KHI MariaDB commit (đặt hàng, yêu cầu đổi/trả), chạy nền để không làm chậm trang.
 * Lỗi thì chỉ ghi số lần thử; GuiEmailJob sẽ gửi lại ở lượt sau.
 */
@Component
@RequiredArgsConstructor
public class GuiEmailNgayListener {

    private static final Logger log = LoggerFactory.getLogger(GuiEmailNgayListener.class);

    private final GuiEmailService guiEmailService;

    /**
     * Gửi email NGAY sau khi transaction commit (@TransactionalEventListener AFTER_COMMIT), chạy ở luồng khác (@Async).
     * Chỉ chạy với các nghiệp vụ có phát OutboxDaGhiEvent (phía admin). Lỗi thì ghi số lần thử, GuiEmailJob gửi lại sau.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void gui(OutboxDaGhiEvent e) {
        if (!guiEmailService.daCauHinh() || !guiEmailService.coMauEmail(e.eventType())) {
            return;
        }
        try {
            guiEmailService.guiSuKien(e.suKienId());
        } catch (RuntimeException ex) {
            log.error("Khong gui ngay duoc email cho su kien {}, job se thu lai", e.suKienId(), ex);
            guiEmailService.ghiThatBai(e.suKienId());
        }
    }
}
