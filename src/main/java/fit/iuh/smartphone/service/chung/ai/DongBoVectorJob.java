package fit.iuh.smartphone.service.chung.ai;

import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Moi phut nhung lai san pham con su kien PRODUCT_CHANGED chua xu ly (lan gui ngay bi loi). Chua co API key thi bo qua. */
@Component
@RequiredArgsConstructor
public class DongBoVectorJob {

    private static final Logger log = LoggerFactory.getLogger(DongBoVectorJob.class);

    private final NoiDungVectorService noiDungVectorService;
    private final TroLyService troLyService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 20_000)
    public void chay() {
        if (!troLyService.isSanSang()) {
            return;
        }
        for (var suKienId : noiDungVectorService.timSuKienCanDongBo()) {
            try {
                noiDungVectorService.xuLySuKien(suKienId); // moi su kien 1 transaction rieng
            } catch (RuntimeException e) {
                log.error("Khong dong bo duoc vector cho su kien {}", suKienId, e);
                noiDungVectorService.ghiThatBai(suKienId);
            }
        }
    }
}
