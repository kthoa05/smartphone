package fit.iuh.smartphone.controller.khachhang.atpay;

import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.atpay.AtPayService;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AtPayControllerTest {
    @Mock AtPayService atPayService;
    @Mock HoSoService hoSoService;
    @Mock TaiKhoanPrincipal user;
    @InjectMocks AtPayController controller;

    @Test void xemLichSuVoiBoLocTienVao() {
        when(user.getId()).thenReturn(21L);
        var model = new ExtendedModelMap();
        assertEquals("account/at-pay", controller.xem(user, "vao", LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-31"), 0, model));
        verify(atPayService).xem(eq(21L), eq("vao"), any(), any(), eq(0));
        assertEquals("vao", model.getAttribute("loc"));
    }

    @Test void loaiKhongHopLeDuocChuyenVeTatCa() {
        when(user.getId()).thenReturn(21L);
        var model = new ExtendedModelMap();
        controller.xem(user, "khong-ton-tai", null, null, 0, model);
        verify(atPayService).xem(21L, "tat-ca", null, null, 0);
        assertEquals("tat-ca", model.getAttribute("loc"));
    }
}
