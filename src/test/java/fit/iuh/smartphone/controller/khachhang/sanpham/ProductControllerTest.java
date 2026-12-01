package fit.iuh.smartphone.controller.khachhang.sanpham;

import com.fasterxml.jackson.databind.ObjectMapper;
import fit.iuh.smartphone.config.hethong.GoiYProperties;
import fit.iuh.smartphone.dto.khachhang.sanpham.SanPhamChiTietView;
import fit.iuh.smartphone.dto.khachhang.sanpham.SoSanhView;
import fit.iuh.smartphone.service.khachhang.sanpham.GoiYSanPhamService;
import fit.iuh.smartphone.service.khachhang.sanpham.ProductService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test tang Controller cho {@link ProductController} (chi tiet / so sanh / danh gia, actor Guest).
 * Dung standalone MockMvc (khong nap Spring context, khong render Thymeleaf): Guest = principal null.
 */
@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock ProductService productService;
    @Mock GoiYSanPhamService goiYSanPhamService;
    @Mock GoiYProperties goiYProps;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        var controller = new ProductController(productService, goiYSanPhamService, goiYProps, new ObjectMapper());
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void donDep() {
        SecurityContextHolder.clearContext();
    }

    // ===================== CHI TIET =====================

    @Nested
    @DisplayName("GET /products/{id}")
    class ChiTiet {

        @Test
        @DisplayName("Guest xem chi tiết -> view shop/product-detail, pbJson là mảng JSON, khachHangId = null")
        void guestXemChiTiet() throws Exception {
            var sp = mock(SanPhamChiTietView.class);
            when(sp.phienBans()).thenReturn(List.of());
            when(productService.chiTiet(5L, null, null)).thenReturn(sp);

            mvc.perform(get("/products/5"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("shop/product-detail"))
                    .andExpect(model().attribute("sp", sp))
                    .andExpect(model().attribute("pbJson", "[]"))
                    .andExpect(model().attributeExists("tuongTu"));

            verify(productService).chiTiet(5L, null, null);
        }

        @Test
        @DisplayName("Lọc đánh giá theo sao được chuyển xuống service")
        void locTheoSao() throws Exception {
            var sp = mock(SanPhamChiTietView.class);
            when(sp.phienBans()).thenReturn(List.of());
            when(productService.chiTiet(5L, 4, null)).thenReturn(sp);

            mvc.perform(get("/products/5").param("sao", "4")).andExpect(status().isOk());
            verify(productService).chiTiet(5L, 4, null);
        }

        @Test
        @DisplayName("Sản phẩm không tồn tại / đang ẩn -> 404")
        void khongTimThay() throws Exception {
            when(productService.chiTiet(eq(999999L), any(), any()))
                    .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));

            mvc.perform(get("/products/999999")).andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("id không phải số -> 400, không gọi service")
        void idKhongPhaiSo() throws Exception {
            mvc.perform(get("/products/abc")).andExpect(status().isBadRequest());
            verify(productService, never()).chiTiet(any(), any(), any());
        }
    }

    // ===================== SO SANH =====================

    @Nested
    @DisplayName("GET /products/compare")
    class SoSanh {

        @SuppressWarnings("unchecked")
        private List<Long> idDuocSoSanh() {
            ArgumentCaptor<List<Long>> cap = ArgumentCaptor.forClass(List.class);
            verify(productService).soSanh(cap.capture());
            return cap.getValue();
        }

        @Test
        @DisplayName("ids rác / trùng được bỏ qua, tối đa 3 máy, giữ thứ tự nhập")
        void locIdVaGioiHan3() throws Exception {
            var kq = mock(SoSanhView.class);
            when(productService.soSanh(any())).thenReturn(kq);

            mvc.perform(get("/products/compare").param("ids", "1, abc,2,2,3,4"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("shop/compare"))
                    .andExpect(model().attribute("ss", kq));

            assertEquals(List.of(1L, 2L, 3L), idDuocSoSanh());
        }

        @Test
        @DisplayName("Tham số 'them' được thêm vào cuối danh sách")
        void themMotMay() throws Exception {
            mvc.perform(get("/products/compare").param("ids", "1,2").param("them", "7"))
                    .andExpect(status().isOk());

            assertEquals(List.of(1L, 2L, 7L), idDuocSoSanh());
        }

        @Test
        @DisplayName("Đã đủ 3 máy thì 'them' bị cắt bỏ")
        void themKhiDaDu3() throws Exception {
            mvc.perform(get("/products/compare").param("ids", "1,2,3").param("them", "7"))
                    .andExpect(status().isOk());

            assertEquals(List.of(1L, 2L, 3L), idDuocSoSanh());
        }

        @Test
        @DisplayName("Không có ids, chỉ có 'them' -> so sánh 1 máy")
        void chiCoThem() throws Exception {
            mvc.perform(get("/products/compare").param("them", "7")).andExpect(status().isOk());

            assertEquals(List.of(7L), idDuocSoSanh());
        }

        @Test
        @DisplayName("Không tham số nào -> danh sách rỗng, vẫn 200")
        void khongThamSo() throws Exception {
            mvc.perform(get("/products/compare")).andExpect(status().isOk());

            assertEquals(List.of(), idDuocSoSanh());
        }
    }

    // ===================== DANH GIA =====================

    @Nested
    @DisplayName("POST /products/{id}/danh-gia")
    class DanhGia {

        @Test
        @DisplayName("Guest gửi đánh giá -> chuyển về /login, không gọi service")
        void guestPhaiDangNhap() throws Exception {
            mvc.perform(post("/products/5/danh-gia").param("soSao", "5").param("binhLuan", "Tốt"))
                    .andExpect(redirectedUrl("/login"));

            verify(productService, never()).guiDanhGia(any(), any(), org.mockito.ArgumentMatchers.anyInt(), any());
        }

        @Test
        @DisplayName("Thiếu số sao hoặc bình luận -> 400")
        void thieuThamSo() throws Exception {
            mvc.perform(post("/products/5/danh-gia").param("binhLuan", "Tốt")).andExpect(status().isBadRequest());
            mvc.perform(post("/products/5/danh-gia").param("soSao", "5")).andExpect(status().isBadRequest());
        }
    }
}
