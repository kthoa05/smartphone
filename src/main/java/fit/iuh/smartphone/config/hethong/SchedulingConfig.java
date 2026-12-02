package fit.iuh.smartphone.config.hethong;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Bật @Scheduled (job tính lại hạng thành viên, job gửi email) và @Async (gửi email ngay sau commit). */
@Configuration
@EnableAsync
@EnableScheduling
public class SchedulingConfig {
}
