package fit.iuh.smartphone.service.chung.email;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Moi phut gui email cho cac su kien outbox. Chua dat MAIL_USERNAME thi khong lam gi. */
@Component
@RequiredArgsConstructor
public class GuiEmailJob {

    private static final Logger log = LoggerFactory.getLogger(GuiEmailJob.class);

    private final GuiEmailService guiEmailService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 15_000)
    public void chay() {
        if (!guiEmailService.daCauHinh()) {
            return;
        }
        for (var suKienId : guiEmailService.timSuKienCanGui()) {
            try {
                guiEmailService.guiSuKien(suKienId); // moi su kien 1 transaction rieng
            } catch (RuntimeException e) {
                log.error("Khong gui duoc email cho su kien {}", suKienId, e);
                guiEmailService.ghiThatBai(suKienId);
            }
        }
    }
}
