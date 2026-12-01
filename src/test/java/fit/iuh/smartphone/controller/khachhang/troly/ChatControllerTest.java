package fit.iuh.smartphone.controller.khachhang.troly;

import fit.iuh.smartphone.service.khachhang.theodoi.TrackingService;
import fit.iuh.smartphone.service.khachhang.troly.DonNhapService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatControllerTest {
    @Mock TroLyService troLyService;
    @Mock DonNhapService donNhapService;
    @Mock TrackingService trackingService;
    @Mock HttpSession session;
    @InjectMocks ChatController controller;

    @Test void troLyChuaSanSangTra503() {
        when(troLyService.isSanSang()).thenReturn(false);
        var response = controller.guiTinNhan(null, "Xin chào", session, new org.springframework.mock.web.MockHttpServletRequest());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        verify(troLyService, never()).traLoi(any(), any(), any());
    }

    @Test void donNhapKhongTonTaiTra204() {
        when(session.getId()).thenReturn("session-1");
        var user = mock(fit.iuh.smartphone.security.TaiKhoanPrincipal.class);
        when(user.getId()).thenReturn(1L);
        when(donNhapService.xem("session-1", 1L)).thenReturn(null);
        var response = controller.donNhap(user, session);
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    }

    @Test void huyDonNhapTra204() {
        when(session.getId()).thenReturn("session-1");
        var response = controller.huyNhap(session);
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(donNhapService).huy("session-1");
    }
}
