package fit.iuh.smartphone.event;

import fit.iuh.smartphone.service.LuuTepService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Transaction rollback -> xoa tep vua upload (MariaDB khong luu thi file tren dia cung khong giu). */
@Component
@RequiredArgsConstructor
public class TepUploadListener {

    private final LuuTepService luuTepService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
    public void xoaKhiRollback(TepDaLuuEvent e) {
        e.urls().forEach(luuTepService::xoa);
    }
}
