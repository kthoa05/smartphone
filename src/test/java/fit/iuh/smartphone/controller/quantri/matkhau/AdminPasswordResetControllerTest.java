package fit.iuh.smartphone.controller.quantri.matkhau;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import fit.iuh.smartphone.service.quantri.matkhau.AdminPasswordResetService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AdminPasswordResetController.class)
@Import(SecurityConfig.class)
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class AdminPasswordResetControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean AdminPasswordResetService service;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    @Test
    @DisplayName("GET /admin/quen-mat-khau -> hien thi form + mailReady")
    void forgotForm() throws Exception {
        when(service.emailReady()).thenReturn(true);

        mvc.perform(get("/admin/quen-mat-khau"))
                .andExpect(view().name("auth/admin-forgot"))
                .andExpect(model().attribute("mailReady", true));
    }

    @Test
    @DisplayName("POST /admin/quen-mat-khau -> gui thanh cong")
    void sendSuccess() throws Exception {
        mvc.perform(post("/admin/quen-mat-khau").with(csrf()).param("email", "admin@example.com"))
                .andExpect(redirectedUrl("/admin/quen-mat-khau"))
                .andExpect(flash().attributeExists("message"));
    }

    @Test
    @DisplayName("POST /admin/quen-mat-khau -> loi nghiep vu")
    void sendBusinessError() throws Exception {
        doThrow(new NghiepVuException("Email server chua san sang")).when(service).request(anyString());

        mvc.perform(post("/admin/quen-mat-khau").with(csrf()).param("email", "admin@example.com"))
                .andExpect(redirectedUrl("/admin/quen-mat-khau"))
                .andExpect(flash().attribute("error", "Email server chua san sang"));
    }

    @Test
    @DisplayName("GET /admin/dat-lai-mat-khau -> valid token")
    void resetForm() throws Exception {
        when(service.valid("tok123")).thenReturn(true);

        mvc.perform(get("/admin/dat-lai-mat-khau").param("token", "tok123"))
                .andExpect(view().name("auth/admin-reset"))
                .andExpect(model().attribute("valid", true))
                .andExpect(model().attribute("token", "tok123"));
    }

    @Test
    @DisplayName("POST /admin/dat-lai-mat-khau -> doi mat khau thanh cong")
    void resetSuccess() throws Exception {
        mvc.perform(post("/admin/dat-lai-mat-khau").with(csrf())
                        .param("token", "tok123")
                        .param("matKhau", "Password@123")
                        .param("nhapLai", "Password@123"))
                .andExpect(redirectedUrl("/admin/login"))
                .andExpect(flash().attributeExists("message"));
    }

    @Test
    @DisplayName("POST /admin/dat-lai-mat-khau -> loi nghiep vu")
    void resetBusinessError() throws Exception {
        doThrow(new NghiepVuException("Token het han")).when(service).update(anyString(), anyString(), anyString());

        mvc.perform(post("/admin/dat-lai-mat-khau").with(csrf())
                        .param("token", "tok123")
                        .param("matKhau", "Password@123")
                        .param("nhapLai", "Password@123"))
                .andExpect(redirectedUrl("/admin/dat-lai-mat-khau?token=tok123"))
                .andExpect(flash().attribute("error", "Token het han"));
    }
}
