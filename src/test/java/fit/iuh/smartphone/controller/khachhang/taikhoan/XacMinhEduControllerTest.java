package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.taikhoan.XacMinhEduService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class XacMinhEduControllerTest {
    @Mock XacMinhEduService xacMinhEduService;
    @Mock TaiKhoanPrincipal user;
    @Mock HttpServletRequest request;
    @InjectMocks XacMinhEduController controller;

    @Test void guiEmailTruongThanhCong() {
        when(user.getId()).thenReturn(8L);
        var ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/tai-khoan/uu-dai#edu", controller.guiEmail(user, " sv@university.edu.vn ", ra));
        verify(xacMinhEduService).guiLienKetEmail(8L, " sv@university.edu.vn ");
        assertTrue(ra.getFlashAttributes().containsKey("message"));
    }

    @Test void guiEmailTruongThatBai() {
        when(user.getId()).thenReturn(8L);
        doThrow(new fit.iuh.smartphone.service.chung.NghiepVuException("Email không hợp lệ"))
                .when(xacMinhEduService).guiLienKetEmail(8L, "abc@gmail.com");
        var ra = new RedirectAttributesModelMap();
        controller.guiEmail(user, "abc@gmail.com", ra);
        assertEquals("Email không hợp lệ", ra.getFlashAttributes().get("error"));
    }

    @Test void guiAnhTheSinhVien() {
        when(user.getId()).thenReturn(8L);
        var file = new MockMultipartFile("anh", "the.jpg", "image/jpeg", new byte[]{1, 2, 3});
        var ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/tai-khoan/uu-dai#edu", controller.theSinhVien(user, file, request, ra));
        verify(xacMinhEduService).xacMinhBangThe(eq(8L), eq(file), any());
    }
}
