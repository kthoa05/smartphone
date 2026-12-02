package fit.iuh.smartphone.service.khachhang.dathang;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Mỗi phút quét đơn VNPay quá hạn 15 phút chưa thanh toán -> tự hủy + hoàn tồn (đặc tả 2.3.2). */
@Component
@RequiredArgsConstructor
public class HuyDonQuaHanJob {

    private static final Logger log = LoggerFactory.getLogger(HuyDonQuaHanJob.class);

    private final DatHangService datHangService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 10_000)
    public void chay() {
        for (var donHangId : datHangService.timDonQuaHan()) {
            try {
                datHangService.huyDonQuaHan(donHangId); // mỗi đơn 1 transaction riêng
            } catch (RuntimeException e) {
                log.error("Khong tu huy duoc don {}", donHangId, e);
            }
        }
    }
}
