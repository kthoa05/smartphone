package fit.iuh.smartphone.service.chung.ai;

import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Mỗi phút nhúng lại sản phẩm còn sự kiện PRODUCT_CHANGED chưa xử lý (lần gửi ngay bị lỗi). Chưa có API key thì bỏ qua. */
@Component
@RequiredArgsConstructor
public class DongBoVectorJob {

    private static final Logger log = LoggerFactory.getLogger(DongBoVectorJob.class);

    private final NoiDungVectorService noiDungVectorService;
    private final TroLyService troLyService;

    /** Chạy 20 giây sau khi khởi động, sau đó cứ xong lượt trước 60 giây lại chạy. */
    @Scheduled(fixedDelay = 60_000, initialDelay = 20_000)
    public void chay() {
        if (!troLyService.isSanSang()) {
            return;
        }
        for (var suKienId : noiDungVectorService.timSuKienCanDongBo()) {
            try {
                noiDungVectorService.xuLySuKien(suKienId); // mỗi sự kiện 1 transaction riêng
            } catch (RuntimeException e) {
                log.error("Khong dong bo duoc vector cho su kien {}", suKienId, e);
                noiDungVectorService.ghiThatBai(suKienId); // tăng số lần thử, lượt sau làm lại
            }
        }
    }
}
