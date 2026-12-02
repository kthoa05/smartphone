package fit.iuh.smartphone.service.khachhang.hangthanhvien;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Tính lại hạng mỗi ngày lúc 00:05 (đặc tả 2.3.6); chạy thêm khi khởi động để bù ngày app tắt lúc 00:05. */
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
                hangThanhVienService.tinhLaiHang(khachHangId); // mỗi khách 1 transaction riêng
            } catch (RuntimeException e) {
                log.error("Khong tinh lai duoc hang cua khach {}", khachHangId, e);
            }
        }
    }
}
