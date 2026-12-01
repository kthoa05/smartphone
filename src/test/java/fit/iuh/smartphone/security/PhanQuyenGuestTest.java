package fit.iuh.smartphone.security;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.controller.khachhang.xacthuc.AuthController;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import fit.iuh.smartphone.service.khachhang.xacthuc.GioiHanDangNhapService;
import fit.iuh.smartphone.service.khachhang.xacthuc.KichHoatTaiKhoanService;
import fit.iuh.smartphone.service.khachhang.xacthuc.TaiKhoanService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ma tran phan quyen cua {@link SecurityConfig} nhin tu actor Guest (chua dang nhap = ROLE_GUEST).
 * Chi kiem tra tang Security (filter chain), khong quan tam handler co ton tai hay khong:
 * duong bi chan tra 302 -> /login (Guest) hoac 403 (da dang nhap sai vai tro);
 * duong cong khai KHONG duoc la 302 /login hay 403.
 */
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
// UploadConfig (WebMvcConfigurer) duoc @WebMvcTest nap vao va can 2 properties nay
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class PhanQuyenGuestTest {

    @Autowired MockMvc mvc;

    @MockitoBean AuthenticationManager authenticationManager;
    @MockitoBean JwtService jwtService;
    @MockitoBean TaiKhoanService taiKhoanService;
    @MockitoBean KichHoatTaiKhoanService kichHoatService;
    @MockitoBean GioiHanDangNhapService gioiHanDangNhap;
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    // ===================== GUEST =====================

    @Nested
    @DisplayName("Guest bị chặn khỏi khu vực cần đăng nhập")
    class GuestBiChan {

        @Test
        @DisplayName("Khu Customer và Admin -> 302 về /login")
        void veTrangDangNhap() throws Exception {
            for (var duongDan : new String[]{"/tai-khoan", "/tai-khoan/uu-dai", "/checkout", "/orders",
                    "/admin", "/admin/don-hang"}) {
                mvc.perform(get(duongDan))
                        .andExpect(status().is3xxRedirection())
                        .andExpect(redirectedUrlPattern("**/login"));
            }
        }

        @Test
        @DisplayName("POST vào khu Customer khi chưa đăng nhập (kèm CSRF) -> 302 về /login")
        void postVeTrangDangNhap() throws Exception {
            mvc.perform(post("/checkout").with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrlPattern("**/login"));
        }
    }

    @Nested
    @DisplayName("Guest vào được các trang công khai")
    class GuestDuocVao {

        @Test
        @DisplayName("Trang chủ, sản phẩm, đăng nhập, đăng ký, giỏ hàng, chat, swagger không bị chặn")
        void khongBiChan() throws Exception {
            for (var duongDan : new String[]{"/", "/products", "/products/1", "/products/compare", "/login",
                    "/admin/login", "/register", "/cart", "/chat/lich-su", "/uploads/a.png",
                    "/css/app.css", "/swagger-ui/index.html", "/v3/api-docs"}) {
                var kq = mvc.perform(get(duongDan)).andReturn().getResponse();
                assertNotEquals(403, kq.getStatus(), duongDan + " khong duoc bi 403");
                assertNotEquals(401, kq.getStatus(), duongDan + " khong duoc bi 401");
                var diaChi = kq.getRedirectedUrl();
                assertNotEquals(true, diaChi != null && diaChi.endsWith("/login"), duongDan + " khong duoc bi day ve /login");
            }
        }
    }

    // ===================== CUSTOMER =====================

    @Nested
    @DisplayName("Customer")
    class Customer {

        @Test
        @WithMockUser(roles = "CUSTOMER")
        @DisplayName("Không vào được khu Admin và trang đăng ký (chỉ dành cho Guest) -> 403")
        void khongVaoDuocAdminVaRegister() throws Exception {
            mvc.perform(get("/admin")).andExpect(status().isForbidden());
            mvc.perform(get("/register")).andExpect(status().isForbidden());
        }
    }

    // ===================== ADMIN =====================

    @Nested
    @DisplayName("Admin")
    class Admin {

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Không dùng được giỏ hàng, thanh toán, khu tài khoản khách -> 403")
        void khongVaoDuocKhuMuaHang() throws Exception {
            for (var duongDan : new String[]{"/cart", "/checkout", "/tai-khoan", "/orders", "/register"}) {
                mvc.perform(get(duongDan)).andExpect(status().isForbidden());
            }
        }
    }
}
