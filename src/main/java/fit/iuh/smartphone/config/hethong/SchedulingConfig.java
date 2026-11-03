package fit.iuh.smartphone.config.hethong;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Bat @Scheduled (job tinh lai hang thanh vien, job gui email) va @Async (gui email ngay sau commit). */
@Configuration
@EnableAsync
@EnableScheduling
public class SchedulingConfig {
}
