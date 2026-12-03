package fit.iuh.smartphone.event.ai;

import fit.iuh.smartphone.event.hethong.OutboxDaGhiEvent;
import fit.iuh.smartphone.service.chung.ai.NoiDungVectorService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Nhúng lại sản phẩm ngay sau khi admin lưu (chạy nền). fallbackExecution vì lưu nội dung Mongo không nằm trong
 * transaction MariaDB. Lỗi thì chỉ ghi số lần thử; DongBoVectorJob sẽ làm lại ở lượt sau.
 */
@Component
@RequiredArgsConstructor
public class DongBoVectorNgayListener {

    private static final Logger log = LoggerFactory.getLogger(DongBoVectorNgayListener.class);

    private final NoiDungVectorService noiDungVectorService;
    private final TroLyService troLyService;

    /**
     * Nhận OutboxDaGhiEvent do AdminCatalogService phát. AFTER_COMMIT: chỉ chạy khi dòng outbox đã commit;
     * Async: chạy ở luồng khác nên admin không phải chờ Gemini nhúng. Chỉ xử lý sự kiện PRODUCT_CHANGED.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void dongBo(OutboxDaGhiEvent e) {
        if (!NoiDungVectorService.SAN_PHAM_THAY_DOI.equals(e.eventType()) || !troLyService.isSanSang()) {
            return;
        }
        try {
            noiDungVectorService.xuLySuKien(e.suKienId());
        } catch (RuntimeException ex) {
            log.error("Khong dong bo ngay duoc vector cho su kien {}, job se thu lai", e.suKienId(), ex);
            noiDungVectorService.ghiThatBai(e.suKienId());
        }
    }
}
