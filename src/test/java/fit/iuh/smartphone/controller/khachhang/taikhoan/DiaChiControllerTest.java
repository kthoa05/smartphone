package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.taikhoan.DiaChiService;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiaChiControllerTest {
    @Mock DiaChiService diaChiService;
    @Mock HoSoService hoSoService;
    @Mock TaiKhoanPrincipal user;
    @InjectMocks DiaChiController controller;

    @Test void danhSachDiaChi() {
        when(user.getId()).thenReturn(4L);
        when(diaChiService.danhSach(4L)).thenReturn(List.of());
        var model = new ExtendedModelMap();
        assertEquals("account/addresses", controller.danhSach(user, model));
        assertEquals(0, model.getAttribute("soDaLuu"));
        assertEquals(List.of(), model.getAttribute("diaChis"));
    }

    @Test void khongChoThemKhiDaDatGioiHan() {
        when(user.getId()).thenReturn(4L);
        when(diaChiService.dem(4L)).thenReturn((long) DiaChiService.SO_DIA_CHI_TOI_DA);
        var ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/tai-khoan/dia-chi", controller.formThem(user, new ExtendedModelMap(), ra));
        assertTrue(ra.getFlashAttributes().containsKey("error"));
    }

    @Test void formThemKhiConCho() {
        when(user.getId()).thenReturn(4L);
        when(diaChiService.dem(4L)).thenReturn(0L);
        assertEquals("account/address-form", controller.formThem(user, new ExtendedModelMap(), new RedirectAttributesModelMap()));
    }
}
