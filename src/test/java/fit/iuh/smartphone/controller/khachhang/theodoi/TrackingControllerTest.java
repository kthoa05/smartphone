package fit.iuh.smartphone.controller.khachhang.theodoi;

import fit.iuh.smartphone.service.khachhang.theodoi.TrackingService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

/** Unit test cho endpoint nhận sự kiện tracking phía Customer/Guest. */
class TrackingControllerTest {
    private TrackingService trackingService;
    private TrackingController controller;
    private HttpSession session;

    @BeforeEach
    void setUp() {
        trackingService = mock(TrackingService.class);
        controller = new TrackingController(trackingService);
        session = mock(HttpSession.class);
        when(session.getId()).thenReturn("session-01");
    }

    @Test
    @DisplayName("Dữ liệu hợp lệ: ghi nhận sự kiện và trả 204")
    void ghiNhanSuKienHopLe() {
        var response = controller.nhanSuKien(null, "{\"event\":\"view\"}", session, null);
        assertEquals(204, response.getStatusCode().value());
        verify(trackingService).ghiTuClient("{\"event\":\"view\"}", null, "session-01");
    }

    @Test
    @DisplayName("Khách tắt tracking: không ghi sự kiện")
    void boQuaKhiTatTracking() {
        var response = controller.nhanSuKien(null, "{\"event\":\"view\"}", session, TrackingController.GIA_TRI_TAT);
        assertEquals(204, response.getStatusCode().value());
        verifyNoInteractions(trackingService);
    }

    @Test
    @DisplayName("Dữ liệu vượt 8000 ký tự: không ghi sự kiện")
    void boQuaDuLieuQuaDai() {
        var response = controller.nhanSuKien(null, "x".repeat(8001), session, null);
        assertEquals(204, response.getStatusCode().value());
        verifyNoInteractions(trackingService);
    }
}
