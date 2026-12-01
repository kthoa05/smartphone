package fit.iuh.smartphone.controller.quantri.ai;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.service.chung.ai.NoiDungVectorService;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

@WebMvcTest(AdminAiController.class)
@Import(SecurityConfig.class)
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class AdminAiControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean NoiDungVectorService noiDungVectorService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    @Test
    @DisplayName("POST /admin/ai/nap-vector -> nap thanh cong, flash success")
    void napVectorThanhCong() throws Exception {
        when(noiDungVectorService.napLaiTatCa()).thenReturn(7);

        mvc.perform(post("/admin/ai/nap-vector").with(csrf()).with(adminAuth()))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST /admin/ai/nap-vector -> loi runtime, flash error")
    void napVectorThatBai() throws Exception {
        when(noiDungVectorService.napLaiTatCa()).thenThrow(new RuntimeException("boom"));

        mvc.perform(post("/admin/ai/nap-vector").with(csrf()).with(adminAuth()))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("error"));
    }

    private static RequestPostProcessor adminAuth() {
        return authentication(adminAuthentication());
    }

    private static Authentication adminAuthentication() {
        var tk = new TaiKhoan();
        tk.setId(1L);
        tk.setEmail("admin@example.com");
        tk.setHoTen("Admin");
        tk.setSoDienThoai("0900000000");
        tk.setMatKhauHash("hash");
        tk.setVaiTro(VaiTro.ADMIN);
        tk.setTrangThai(TrangThaiTaiKhoan.HOAT_DONG);
        tk.setDaKichHoat(true);
        var principal = new TaiKhoanPrincipal(tk);
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }
}
