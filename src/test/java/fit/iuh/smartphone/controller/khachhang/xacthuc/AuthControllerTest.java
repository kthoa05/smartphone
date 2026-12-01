package fit.iuh.smartphone.controller.khachhang.xacthuc;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.dto.khachhang.xacthuc.DangKyForm;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import fit.iuh.smartphone.service.khachhang.xacthuc.GioiHanDangNhapService;
import fit.iuh.smartphone.service.khachhang.xacthuc.KichHoatTaiKhoanService;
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
import static org.mockito.Mockito.doThrow;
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
    @MockitoBean KichHoatTaiKhoanService kichHoatService;
    @MockitoBean GioiHanDangNhapService gioiHanDangNhap;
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
        when(gioiHanDangNhap.ghiNhanSai(any())).thenReturn(4);
        when(gioiHanDangNhap.getThoiGianKhoaPhut()).thenReturn(15L);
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
            verify(gioiHanDangNhap).xoaDemSai("linh.vu@example.com");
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
            verify(gioiHanDangNhap).ghiNhanSai("linh.vu@example.com");
        }

        @Test
        @DisplayName("Sai mật khẩu lần thứ 5 liên tiếp -> /login?error=locked, báo 15 phút")
        void saiLanThu5BiKhoa() throws Exception {
            when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
            when(gioiHanDangNhap.ghiNhanSai("linh.vu@example.com")).thenReturn(0);

            mvc.perform(dangNhap("linh.vu@example.com", "sai-lan-5"))
                    .andExpect(redirectedUrl("/login?error=locked"))
                    .andExpect(flash().attribute("phutConKhoa", 15L));
        }

        @Test
        @DisplayName("Đang bị tạm khóa -> không gọi xác thực kể cả đúng mật khẩu, không cấp cookie")
        void dangBiKhoaKhongXacThuc() throws Exception {
            when(gioiHanDangNhap.phutConBiKhoa("linh.vu@example.com")).thenReturn(12L);

            mvc.perform(dangNhap("linh.vu@example.com", "Password@123"))
                    .andExpect(redirectedUrl("/login?error=locked"))
                    .andExpect(flash().attribute("phutConKhoa", 12L))
                    .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
            verify(authenticationManager, never()).authenticate(any());
        }

        @Test
        @DisplayName("Tài khoản bị khóa / chưa kích hoạt không tính là sai mật khẩu")
        void disabledKhongTangBoDem() throws Exception {
            when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("locked"));

            mvc.perform(dangNhap("bi.khoa@example.com", "Password@123"));
            verify(gioiHanDangNhap, never()).ghiNhanSai(any());
        }

        @Test
        @DisplayName("Tài khoản bị khóa -> /login?error=disabled")
        void taiKhoanBiKhoa() throws Exception {
            when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("locked"));

            mvc.perform(dangNhap("bi.khoa@example.com", "Password@123"))
                    .andExpect(redirectedUrl("/login?error=disabled"));
        }

        @Test
        @DisplayName("Tài khoản chưa kích hoạt -> /login?error=inactive, mang email sang form gửi lại")
        void chuaKichHoat() throws Exception {
            when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("inactive"));
            when(kichHoatService.chuaKichHoat("moi@example.com")).thenReturn(true);

            mvc.perform(dangNhap("moi@example.com", "Password@123"))
                    .andExpect(redirectedUrl("/login?error=inactive"))
                    .andExpect(flash().attribute("emailChuaKichHoat", "moi@example.com"))
                    .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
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

    @Nested
    @DisplayName("POST /admin/login")
    class DangNhapAdmin {

        @Test
        @DisplayName("Admin đang bị tạm khóa -> /admin/login?error=locked")
        void adminBiKhoa() throws Exception {
            when(gioiHanDangNhap.phutConBiKhoa("admin@dienthoai.vn")).thenReturn(5L);

            mvc.perform(post("/admin/login").with(csrf()).param("email", "admin@dienthoai.vn").param("matKhau", "x"))
                    .andExpect(redirectedUrl("/admin/login?error=locked"));
            verify(authenticationManager, never()).authenticate(any());
        }

        @Test
        @DisplayName("Admin sai mật khẩu -> tăng bộ đếm, /admin/login?error=bad")
        void adminSaiMatKhau() throws Exception {
            when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

            mvc.perform(post("/admin/login").with(csrf()).param("email", "admin@dienthoai.vn").param("matKhau", "x"))
                    .andExpect(redirectedUrl("/admin/login?error=bad"))
                    .andExpect(flash().attribute("soLanConLai", 4));
            verify(gioiHanDangNhap).ghiNhanSai("admin@dienthoai.vn");
        }
    }

    // ===================== DANG KY =====================

    @Nested
    @DisplayName("POST /register")
    class DangKy {

        @Test
        @DisplayName("Form hợp lệ -> tạo tài khoản, gửi email kích hoạt, redirect /login?registered")
        void thanhCong() throws Exception {
            var taiKhoan = new TaiKhoan();
            taiKhoan.setEmail("test.moi@example.com");
            when(taiKhoanService.dangKy(any(DangKyForm.class))).thenReturn(taiKhoan);

            mvc.perform(dangKy(formHopLe()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?registered"))
                    .andExpect(flash().attribute("message", containsString("test.moi@example.com")));
            verify(kichHoatService).guiEmailKichHoat(taiKhoan);
        }

        @Test
        @DisplayName("Email trùng -> không gửi email kích hoạt")
        void emailTrungKhongGuiMail() throws Exception {
            when(taiKhoanService.dangKy(any())).thenThrow(new IllegalArgumentException("Email da duoc su dung"));

            mvc.perform(dangKy(formHopLe())).andExpect(view().name("auth/register"));
            verify(kichHoatService, never()).guiEmailKichHoat(any());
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

    // ===================== KICH HOAT =====================

    @Nested
    @DisplayName("Kích hoạt tài khoản qua email")
    class KichHoat {

        @Test
        @DisplayName("GET /kich-hoat token đúng -> /login?activated (Guest truy cập được)")
        void thanhCong() throws Exception {
            mvc.perform(get("/kich-hoat").param("token", "tok"))
                    .andExpect(redirectedUrl("/login?activated"));
            verify(kichHoatService).kichHoat("tok");
        }

        @Test
        @DisplayName("Token hết hạn / sai -> /login?error=activate kèm thông báo")
        void tokenSai() throws Exception {
            doThrow(new NghiepVuException("Liên kết kích hoạt đã hết hạn")).when(kichHoatService).kichHoat("cu");

            mvc.perform(get("/kich-hoat").param("token", "cu"))
                    .andExpect(redirectedUrl("/login?error=activate"))
                    .andExpect(flash().attribute("loiKichHoat", "Liên kết kích hoạt đã hết hạn"));
        }

        @Test
        @DisplayName("POST /kich-hoat/gui-lai -> /login?resent, cùng một thông báo dù email có tồn tại hay không")
        void guiLai() throws Exception {
            mvc.perform(post("/kich-hoat/gui-lai").with(csrf()).param("email", "ai@example.com"))
                    .andExpect(redirectedUrl("/login?resent"))
                    .andExpect(flash().attributeExists("message"));
            verify(kichHoatService).guiLai("ai@example.com");
        }

        @Test
        @DisplayName("Gửi lại thiếu CSRF -> 403")
        void guiLaiThieuCsrf() throws Exception {
            mvc.perform(post("/kich-hoat/gui-lai").param("email", "ai@example.com"))
                    .andExpect(status().isForbidden());
            verify(kichHoatService, never()).guiLai(any());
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
