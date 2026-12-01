package fit.iuh.smartphone.controller.khachhang.giohang;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import fit.iuh.smartphone.service.khachhang.dathang.KhuyenMaiService;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.sanpham.CatalogService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test tang Controller cho {@link CartController} (gio hang Session/Redis, actor Guest + Customer).
 * {@code @WebMvcTest} dung SecurityConfig that nen kiem tra duoc luat phan quyen:
 * Guest (anonymous = ROLE_GUEST) duoc dung gio hang, thieu CSRF bi chan, Admin khong duoc mua hang.
 * Service bi mock -> khong can DB / Redis.
 */
@WebMvcTest(CartController.class)
@Import(SecurityConfig.class)
// UploadConfig (WebMvcConfigurer) duoc @WebMvcTest nap vao va can 2 properties nay
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class CartControllerTest {

    @Autowired MockMvc mvc;

    // Phu thuoc cua CartController
    @MockitoBean GioHangService gioHangService;
    @MockitoBean DatHangService datHangService;
    @MockitoBean KhuyenMaiService khuyenMaiService;
    @MockitoBean CatalogService catalogService;
    // Phu thuoc cua SecurityConfig va cac @ControllerAdvice (header gio hang, menu)
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    // ===================== PHAN QUYEN + CSRF =====================

    @Nested
    @DisplayName("Phân quyền & CSRF")
    class PhanQuyen {

        @Test
        @DisplayName("Guest (chưa đăng nhập) thêm vào giỏ được, không bị đẩy về /login")
        void guestDuocThemVaoGio() throws Exception {
            mvc.perform(post("/cart/them").with(csrf()).param("phienBanId", "1"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/"));
            verify(gioHangService).them(any(HttpSession.class), eq(1L), eq(1));
        }

        @Test
        @WithMockUser(roles = "CUSTOMER")
        @DisplayName("Customer cũng dùng được giỏ hàng")
        void customerDuocThemVaoGio() throws Exception {
            mvc.perform(post("/cart/them").with(csrf()).param("phienBanId", "1"))
                    .andExpect(redirectedUrl("/"));
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Admin không được dùng giỏ hàng -> 403, không gọi service")
        void adminBiChan() throws Exception {
            mvc.perform(post("/cart/them").with(csrf()).param("phienBanId", "1"))
                    .andExpect(status().isForbidden());
            verifyNoInteractions(gioHangService);
        }

        @Test
        @DisplayName("Thiếu CSRF token -> 403, không gọi service")
        void thieuCsrf() throws Exception {
            mvc.perform(post("/cart/them").param("phienBanId", "1"))
                    .andExpect(status().isForbidden());
            verifyNoInteractions(gioHangService);
        }
    }

    // ===================== THEM VAO GIO =====================

    @Nested
    @DisplayName("POST /cart/them")
    class ThemVaoGio {

        @Test
        @DisplayName("Thêm thành công -> về trang chủ kèm thông báo")
        void thanhCong() throws Exception {
            mvc.perform(post("/cart/them").with(csrf()).param("phienBanId", "1").param("soLuong", "2"))
                    .andExpect(redirectedUrl("/"))
                    .andExpect(flash().attribute("message", "Đã thêm vào giỏ hàng"));
            verify(gioHangService).them(any(HttpSession.class), eq(1L), eq(2));
        }

        @Test
        @DisplayName("quayLai là trang chi tiết sản phẩm hợp lệ -> quay lại đúng trang đó")
        void quayLaiTrangChiTiet() throws Exception {
            mvc.perform(post("/cart/them").with(csrf()).param("phienBanId", "1").param("quayLai", "/products/5"))
                    .andExpect(redirectedUrl("/products/5"));
        }

        @Test
        @DisplayName("quayLai trỏ ra ngoài / vào trang khác -> bỏ qua, về trang chủ (chống open-redirect)")
        void quayLaiKhongHopLe() throws Exception {
            for (var quayLai : new String[]{"https://evil.example.com", "//evil.example.com", "/admin",
                    "/products/5/../../admin", "/products/abc"}) {
                mvc.perform(post("/cart/them").with(csrf()).param("phienBanId", "1").param("quayLai", quayLai))
                        .andExpect(redirectedUrl("/"));
            }
        }

        @Test
        @DisplayName("Mua ngay từ trang chi tiết -> thêm vào giỏ rồi sang /checkout")
        void muaNgay() throws Exception {
            mvc.perform(post("/cart/them").with(csrf()).param("phienBanId", "1").param("muaNgay", "true"))
                    .andExpect(redirectedUrl("/checkout"));
            verify(gioHangService).them(any(HttpSession.class), eq(1L), eq(1));
        }

        @Test
        @DisplayName("Vượt tồn kho -> flash error, về trang chủ")
        void loiNghiepVu() throws Exception {
            doThrow(new NghiepVuException("Phiên bản này chỉ còn 3 sản phẩm"))
                    .when(gioHangService).them(any(HttpSession.class), eq(9L), anyInt());

            mvc.perform(post("/cart/them").with(csrf()).param("phienBanId", "9").param("soLuong", "5"))
                    .andExpect(redirectedUrl("/"))
                    .andExpect(flash().attribute("error", "Phiên bản này chỉ còn 3 sản phẩm"))
                    .andExpect(flash().attributeCount(1));
        }

        @Test
        @DisplayName("Thiếu hoặc sai kiểu phienBanId -> 400, không gọi service")
        void thamSoSai() throws Exception {
            mvc.perform(post("/cart/them").with(csrf())).andExpect(status().isBadRequest());
            mvc.perform(post("/cart/them").with(csrf()).param("phienBanId", "abc")).andExpect(status().isBadRequest());
            verifyNoInteractions(gioHangService);
        }
    }

    // ===================== THEM NHANH / MUA NGAY TU THE SAN PHAM =====================

    @Nested
    @DisplayName("Thêm nhanh / Mua ngay từ thẻ sản phẩm")
    class TheSanPham {

        @Test
        @DisplayName("Thêm nhanh: quay về đúng trang danh sách (trang âm -> 0, ve=cart -> /cart)")
        void themNhanhDieuHuong() throws Exception {
            mvc.perform(post("/cart/them-nhanh/5").with(csrf()))
                    .andExpect(redirectedUrl("/?page=0"))
                    .andExpect(flash().attribute("message", "Đã thêm vào giỏ hàng"));
            mvc.perform(post("/cart/them-nhanh/5").with(csrf()).param("trang", "3")).andExpect(redirectedUrl("/?page=3"));
            mvc.perform(post("/cart/them-nhanh/5").with(csrf()).param("trang", "-2")).andExpect(redirectedUrl("/?page=0"));
            mvc.perform(post("/cart/them-nhanh/5").with(csrf()).param("ve", "cart")).andExpect(redirectedUrl("/cart"));

            verify(gioHangService, times(4)).themNhanh(any(HttpSession.class), eq(5L));
        }

        @Test
        @DisplayName("Thêm nhanh sản phẩm hết hàng -> flash error")
        void themNhanhHetHang() throws Exception {
            doThrow(new NghiepVuException("Sản phẩm đã hết hàng"))
                    .when(gioHangService).themNhanh(any(HttpSession.class), eq(5L));

            mvc.perform(post("/cart/them-nhanh/5").with(csrf()))
                    .andExpect(redirectedUrl("/?page=0"))
                    .andExpect(flash().attribute("error", "Sản phẩm đã hết hàng"));
        }

        @Test
        @DisplayName("Mua ngay -> sang /checkout/mua-ngay")
        void muaNgay() throws Exception {
            mvc.perform(post("/cart/mua-ngay/5").with(csrf())).andExpect(redirectedUrl("/checkout/mua-ngay"));
            verify(gioHangService).muaNgay(any(HttpSession.class), eq(5L));
        }

        @Test
        @DisplayName("Mua ngay sản phẩm hết hàng -> về trang chủ kèm lỗi")
        void muaNgayHetHang() throws Exception {
            doThrow(new NghiepVuException("Sản phẩm đã hết hàng"))
                    .when(gioHangService).muaNgay(any(HttpSession.class), eq(5L));

            mvc.perform(post("/cart/mua-ngay/5").with(csrf()))
                    .andExpect(redirectedUrl("/"))
                    .andExpect(flash().attribute("error", "Sản phẩm đã hết hàng"));
        }
    }

    // ===================== SUA / XOA =====================

    @Nested
    @DisplayName("Sửa / xóa / tích chọn dòng giỏ hàng")
    class SuaXoa {

        @Test
        @DisplayName("Cập nhật vượt tồn kho -> flash error, về /cart")
        void capNhatVuotTon() throws Exception {
            doThrow(new NghiepVuException("Phiên bản này chỉ còn 2 sản phẩm"))
                    .when(gioHangService).capNhat(any(HttpSession.class), eq(3L), eq(9));

            mvc.perform(post("/cart/cap-nhat").with(csrf()).param("phienBanId", "3").param("soLuong", "9"))
                    .andExpect(redirectedUrl("/cart"))
                    .andExpect(flash().attribute("error", "Phiên bản này chỉ còn 2 sản phẩm"));
        }

        @Test
        @DisplayName("Xóa 1 dòng khỏi giỏ")
        void xoaMotDong() throws Exception {
            mvc.perform(post("/cart/xoa").with(csrf()).param("phienBanId", "3"))
                    .andExpect(redirectedUrl("/cart"))
                    .andExpect(flash().attribute("message", "Đã xóa sản phẩm khỏi giỏ hàng"));
            verify(gioHangService).xoa(any(HttpSession.class), eq(3L));
        }

        @Test
        @DisplayName("Checkbox không gửi tham số 'chon' -> hiểu là bỏ chọn dòng")
        void boChonDong() throws Exception {
            mvc.perform(post("/cart/chon").with(csrf()).param("phienBanId", "3")).andExpect(redirectedUrl("/cart"));
            verify(gioHangService).datChon(any(HttpSession.class), eq(3L), eq(false));
        }

        @Test
        @DisplayName("Xóa đã chọn khi chưa chọn gì -> báo lỗi, không xóa")
        void xoaDaChonKhiChuaChon() throws Exception {
            when(gioHangService.layIdDaChon(any(HttpSession.class))).thenReturn(Set.of());

            mvc.perform(post("/cart/xoa-da-chon").with(csrf()))
                    .andExpect(redirectedUrl("/cart"))
                    .andExpect(flash().attribute("error", "Bạn chưa chọn sản phẩm nào để xóa"));
            verify(gioHangService, never()).xoaDaChon(any(HttpSession.class));
        }

        @Test
        @DisplayName("Xóa đã chọn khi có dòng được chọn -> xóa")
        void xoaDaChon() throws Exception {
            when(gioHangService.layIdDaChon(any(HttpSession.class))).thenReturn(Set.of(1L));

            mvc.perform(post("/cart/xoa-da-chon").with(csrf()))
                    .andExpect(flash().attribute("message", "Đã xóa các sản phẩm đã chọn"));
            verify(gioHangService).xoaDaChon(any(HttpSession.class));
        }

        @Test
        @DisplayName("Xóa tất cả -> làm trống giỏ")
        void xoaTatCa() throws Exception {
            mvc.perform(post("/cart/xoa-tat-ca").with(csrf()))
                    .andExpect(redirectedUrl("/cart"))
                    .andExpect(flash().attribute("message", "Đã xóa toàn bộ giỏ hàng"));
            verify(gioHangService).lamTrong(any(HttpSession.class));
        }
    }

    // ===================== MA GIAM GIA =====================

    @Nested
    @DisplayName("Mã giảm giá (chỉ Customer)")
    class MaGiamGia {

        @Test
        @DisplayName("Guest nhập mã -> yêu cầu đăng nhập, không lưu mã vào Session")
        void guestPhaiDangNhap() throws Exception {
            mvc.perform(post("/cart/ma").with(csrf()).param("ma", "EDU5"))
                    .andExpect(redirectedUrl("/cart"))
                    .andExpect(flash().attribute("error", "Vui lòng đăng nhập để dùng mã giảm giá"));
            verify(gioHangService, never()).datMa(any(HttpSession.class), any());
            verifyNoInteractions(datHangService);
        }

        @Test
        @DisplayName("Guest bỏ mã vẫn chạy được (không lỗi)")
        void guestBoMa() throws Exception {
            mvc.perform(post("/cart/bo-ma").with(csrf())).andExpect(redirectedUrl("/cart"));
            verify(gioHangService).boMa(any(HttpSession.class));
        }
    }
}
