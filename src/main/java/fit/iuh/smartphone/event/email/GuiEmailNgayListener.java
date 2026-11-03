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
 * Gui email ngay SAU KHI MariaDB commit (dat hang, yeu cau doi/tra), chay nen de khong lam cham trang.
 * Loi thi chi ghi so lan thu; GuiEmailJob se gui lai o luot sau.
 */
@Component
@RequiredArgsConstructor
public class GuiEmailNgayListener {

    private static final Logger log = LoggerFactory.getLogger(GuiEmailNgayListener.class);

    private final GuiEmailService guiEmailService;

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
