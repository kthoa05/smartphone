package fit.iuh.smartphone.service.khachhang.dathang;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Moi phut quet don VNPay qua han 15 phut chua thanh toan -> tu huy + hoan ton (dac ta 2.3.2). */
@Component
@RequiredArgsConstructor
public class HuyDonQuaHanJob {

    private static final Logger log = LoggerFactory.getLogger(HuyDonQuaHanJob.class);

    private final DatHangService datHangService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 10_000)
    public void chay() {
        for (var donHangId : datHangService.timDonQuaHan()) {
            try {
                datHangService.huyDonQuaHan(donHangId); // moi don 1 transaction rieng
            } catch (RuntimeException e) {
                log.error("Khong tu huy duoc don {}", donHangId, e);
            }
        }
    }
}
