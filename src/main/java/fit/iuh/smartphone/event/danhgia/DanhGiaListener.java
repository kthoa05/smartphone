package fit.iuh.smartphone.event.danhgia;

import fit.iuh.smartphone.repository.danhgia.DanhGiaMoRongRepository;
import fit.iuh.smartphone.service.chung.LuuTepService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** MariaDB truoc, Mongo / dia sau (CLAUDE.md muc 4). */
@Component
@RequiredArgsConstructor
public class DanhGiaListener {

    private static final Logger log = LoggerFactory.getLogger(DanhGiaListener.class);

    private final DanhGiaMoRongRepository moRongRepository;
    private final LuuTepService luuTepService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void ghiMongo(DanhGiaDaGuiEvent e) {
        if (e.moRongs().isEmpty()) {
            return;
        }
        try {
            moRongRepository.saveAll(e.moRongs());
        } catch (RuntimeException ex) {
            // Danh gia (sao + binh luan) da luu o Maria; chi mat tag / anh -> log de xu ly tay
            log.error("Khong ghi duoc danh_gia_mo_rong cho danh gia {}",
                    e.moRongs().stream().map(m -> m.getDanhGiaId()).toList(), ex);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
    public void xoaTepKhiRollback(DanhGiaDaGuiEvent e) {
        e.urlDaLuu().forEach(luuTepService::xoa);
    }
}
