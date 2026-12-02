package fit.iuh.smartphone.config.hethong;

import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Session bị hủy (đăng xuất, hết hạn) thì xóa luôn giỏ cart:{sessionId} trong Redis:
 * id session cũ không dùng lại được nên không để key mồ côi cho đến hết TTL.
 */
@Component
@RequiredArgsConstructor
public class GioHangSessionListener implements HttpSessionListener {

    private final GioHangService gioHangService;

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        gioHangService.xoaTheoSessionId(se.getSession().getId());
    }
}
