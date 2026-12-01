package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.dto.khachhang.taikhoan.DoiMatKhauForm;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaiKhoanControllerTest {
    @Mock HoSoService hoSoService;
    @Mock DoiTraProperties doiTraProperties;
    @Mock TaiKhoanPrincipal user;
    @Mock HttpServletRequest request;
    @InjectMocks TaiKhoanController controller;

    @Test void trangTaiKhoanChuyenDenHoSo() {
        assertEquals("redirect:/tai-khoan/ho-so", controller.trangTaiKhoan());
    }

    @Test void hienThiHoSo() {
        when(user.getId()).thenReturn(3L);
        var model = new ExtendedModelMap();
        assertEquals("account/profile", controller.xemHoSo(user, model));
        assertEquals(false, model.getAttribute("cheDoSua"));
        verify(hoSoService).layHoSo(3L);
    }

    @Test void matKhauNhapLaiKhongKhop() {
        when(user.getId()).thenReturn(3L);
        var form = new DoiMatKhauForm();
        form.setMatKhauHienTai("OldPass@123");
        form.setMatKhauMoi("NewPass@123");
        form.setNhapLaiMatKhauMoi("Different@123");
        var br = new BeanPropertyBindingResult(form, "form");
        var model = new ExtendedModelMap();
        assertEquals("account/change-password", controller.doiMatKhau(user, form, br, request, model, new RedirectAttributesModelMap()));
        assertTrue(br.hasFieldErrors("nhapLaiMatKhauMoi"));
        assertNull(form.getMatKhauMoi());
        verify(hoSoService, never()).doiMatKhau(any(), any(), any(), any());
    }

    @Test void matKhauMoiGiongMatKhauCu() {
        when(user.getId()).thenReturn(3L);
        var form = new DoiMatKhauForm();
        form.setMatKhauHienTai("SamePass@123");
        form.setMatKhauMoi("SamePass@123");
        form.setNhapLaiMatKhauMoi("SamePass@123");
        var br = new BeanPropertyBindingResult(form, "form");
        controller.doiMatKhau(user, form, br, request, new ExtendedModelMap(), new RedirectAttributesModelMap());
        assertTrue(br.hasFieldErrors("matKhauMoi"));
    }
}
