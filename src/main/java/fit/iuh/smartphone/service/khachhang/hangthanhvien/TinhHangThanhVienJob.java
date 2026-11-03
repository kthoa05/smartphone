package fit.iuh.smartphone.service.khachhang.hangthanhvien;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Tinh lai hang moi ngay luc 00:05 (dac ta 2.3.6); chay them khi khoi dong de bu ngay app tat luc 00:05. */
@Component
@RequiredArgsConstructor
public class TinhHangThanhVienJob {

    private static final Logger log = LoggerFactory.getLogger(TinhHangThanhVienJob.class);

    private final HangThanhVienService hangThanhVienService;

    @EventListener(ApplicationReadyEvent.class)
    public void khiKhoiDong() {
        chay();
    }

    @Scheduled(cron = "0 5 0 * * *")
    public void chay() {
        for (var khachHangId : hangThanhVienService.layTatCaKhachHangId()) {
            try {
                hangThanhVienService.tinhLaiHang(khachHangId); // moi khach 1 transaction rieng
            } catch (RuntimeException e) {
                log.error("Khong tinh lai duoc hang cua khach {}", khachHangId, e);
            }
        }
    }
}
