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

    /** Tính lại hạng 1 lần ngay khi app khởi động xong (ApplicationReadyEvent), phòng app tắt qua đêm bỏ lỡ lượt 00:05. */
    @EventListener(ApplicationReadyEvent.class)
    public void khiKhoiDong() {
        chay();
    }

    /**
     * Chạy 00:05 mỗi ngày (cron "0 5 0 * * *"): tính lại hạng mọi khách theo chi tiêu 12 tháng gần nhất (cửa sổ trượt nên hạng có thể tụt).
     * Mỗi khách 1 transaction riêng; lỗi 1 khách chỉ ghi log, không dừng cả job.
     */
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
