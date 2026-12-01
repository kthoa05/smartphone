package fit.iuh.smartphone.controller.khachhang.xacthuc;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.dto.khachhang.xacthuc.DangKyForm;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import fit.iuh.smartphone.service.khachhang.xacthuc.TaiKhoanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Test tang Controller cho {@link AuthController} (actor Guest -> Customer).
 * {@code @WebMvcTest} chi dung tang web + SecurityConfig that; service/JWT bi mock -> khong can DB.
 * Kiem tra: redirect, cookie JWT, validation form, loi nghiep vu, CSRF va phan quyen.
 */
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
// UploadConfig (WebMvcConfigurer) duoc @WebMvcTest nap vao va can 2 properties nay
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class AuthControllerTest {

    @Autowired MockMvc mvc;

    // Phu thuoc cua AuthController
    @MockitoBean AuthenticationManager authenticationManager;
    @MockitoBean JwtService jwtService;
    @MockitoBean TaiKhoanService taiKhoanService;
    // Phu thuoc cua SecurityConfig va cac @ControllerAdvice (header gio hang, menu)
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    // Template fragments/chat-widget goi @troLyService.sanSang khi render view auth/register
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    @BeforeEach
    void setUp() {
        when(jwtService.generateToken(any())).thenReturn("fake.jwt.token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);
    }

    // ===================== DANG NHAP =====================

    @Nested
    @DisplayName("POST /login")
    class DangNhap {

        @Test
        @DisplayName("Customer đúng mật khẩu -> về trang chủ, nhận cookie JWT HttpOnly")
        void thanhCong() throws Exception {
            dangNhapThanhCongVoiVaiTro("ROLE_CUSTOMER");

            mvc.perform(dangNhap("linh.vu@example.com", "Password@123"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/"))
                    .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString(JwtService.COOKIE_NAME + "=fake.jwt.token")))
                    .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")));
        }

        @Test
        @DisplayName("Tài khoản ADMIN đăng nhập ở form khách -> chuyển về /admin")
        void adminVeTrangQuanTri() throws Exception {
            dangNhapThanhCongVoiVaiTro("ROLE_ADMIN");

            mvc.perform(dangNhap("admin@dienthoai.vn", "Password@123"))
                    .andExpect(redirectedUrl("/admin"));
        }

        @Test
        @DisplayName("Sai mật khẩu -> /login?error=bad, không cấp cookie")
        void saiMatKhau() throws Exception {
            when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

            mvc.perform(dangNhap("linh.vu@example.com", "sai-mat-khau"))
                    .andExpect(redirectedUrl("/login?error=bad"))
                    .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
            verify(jwtService, never()).generateToken(any());
        }

        @Test
        @DisplayName("Tài khoản bị khóa / chưa kích hoạt -> /login?error=disabled")
        void taiKhoanBiKhoa() throws Exception {
            when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("locked"));

            mvc.perform(dangNhap("bi.khoa@example.com", "Password@123"))
                    .andExpect(redirectedUrl("/login?error=disabled"));
        }

        @Test
        @DisplayName("Thiếu CSRF token -> 403, không gọi xác thực")
        void thieuCsrf() throws Exception {
            mvc.perform(post("/login").param("email", "a@b.vn").param("matKhau", "x"))
                    .andExpect(status().isForbidden());
            verify(authenticationManager, never()).authenticate(any());
        }

        @Test
        @DisplayName("Thiếu tham số matKhau -> 400 Bad Request")
        void thieuThamSo() throws Exception {
            mvc.perform(post("/login").with(csrf()).param("email", "a@b.vn"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ===================== DANG KY =====================

    @Nested
    @DisplayName("POST /register")
    class DangKy {

        @Test
        @DisplayName("Form hợp lệ -> tạo tài khoản, redirect /login?registered kèm flash message")
        void thanhCong() throws Exception {
            mvc.perform(dangKy(formHopLe()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?registered"))
                    .andExpect(flash().attributeExists("message"));
            verify(taiKhoanService).dangKy(any(DangKyForm.class));
        }

        @Test
        @DisplayName("Mật khẩu nhập lại không khớp -> ở lại form, lỗi field nhapLaiMatKhau")
        void matKhauKhongKhop() throws Exception {
            var form = formHopLe();
            form.setNhapLaiMatKhau("KhacHoanToan1");

            mvc.perform(dangKy(form))
                    .andExpect(status().isOk())
                    .andExpect(view().name("auth/register"))
                    .andExpect(model().attributeHasFieldErrors("form", "nhapLaiMatKhau"));
            verify(taiKhoanService, never()).dangKy(any());
        }

        @Test
        @DisplayName("Email sai định dạng, SĐT sai -> lỗi validation, không gọi service")
        void duLieuKhongHopLe() throws Exception {
            var form = formHopLe();
            form.setEmail("khong-phai-email");
            form.setSoDienThoai("12345");

            mvc.perform(dangKy(form))
                    .andExpect(view().name("auth/register"))
                    .andExpect(model().attributeHasFieldErrors("form", "email", "soDienThoai"));
            verify(taiKhoanService, never()).dangKy(any());
        }

        @Test
        @DisplayName("Email đã được sử dụng -> service báo lỗi, ở lại form với global error")
        void emailTrung() throws Exception {
            when(taiKhoanService.dangKy(any())).thenThrow(new IllegalArgumentException("Email da duoc su dung"));

            mvc.perform(dangKy(formHopLe()))
                    .andExpect(status().isOk())
                    .andExpect(view().name("auth/register"))
                    .andExpect(model().attributeHasErrors("form"));
        }

        @Test
        @WithMockUser(roles = "CUSTOMER")
        @DisplayName("Customer đã đăng nhập vào /register -> bị chặn (chỉ Guest)")
        void customerKhongDuocDangKy() throws Exception {
            mvc.perform(get("/register"))
                    .andExpect(status().isForbidden());
        }
    }

    // ===================== HELPERS =====================

    private void dangNhapThanhCongVoiVaiTro(String role) {
        var user = new User("user@example.com", "hash", List.of(new SimpleGrantedAuthority(role)));
        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    private static MockHttpServletRequestBuilder dangNhap(String email, String matKhau) {
        return post("/login").with(csrf())
                .param("email", email)
                .param("matKhau", matKhau);
    }

    private static MockHttpServletRequestBuilder dangKy(DangKyForm f) {
        return post("/register").with(csrf())
                .param("hoTen", f.getHoTen())
                .param("email", f.getEmail())
                .param("soDienThoai", f.getSoDienThoai())
                .param("matKhau", f.getMatKhau())
                .param("nhapLaiMatKhau", f.getNhapLaiMatKhau())
                .param("diaChiCuThe", f.getDiaChiCuThe())
                .param("phuongXa", f.getPhuongXa())
                .param("tinhThanh", f.getTinhThanh());
    }

    private static DangKyForm formHopLe() {
        var f = new DangKyForm();
        f.setHoTen("Nguyễn Văn Test");
        f.setEmail("test.moi@example.com");
        f.setSoDienThoai("0912345678");
        f.setMatKhau("Password@123");
        f.setNhapLaiMatKhau("Password@123");
        f.setDiaChiCuThe("12 Nguyễn Văn Bảo");
        f.setPhuongXa("Phường 4");
        f.setTinhThanh("TP. Hồ Chí Minh");
        return f;
    }
}
