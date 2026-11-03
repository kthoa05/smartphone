package fit.iuh.smartphone.config.hethong;

import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Session bi huy (dang xuat, het han) thi xoa luon gio cart:{sessionId} trong Redis:
 * id session cu khong dung lai duoc nen khong de key mo coi cho den het TTL.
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
