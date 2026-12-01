package fit.iuh.smartphone.controller.khachhang.theodoi;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.theodoi.TrackingService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test tang Controller cho {@link TrackingController} (ghi hanh vi xem san pham de goi y, actor Guest + Customer).
 * Endpoint luon tra 204; chi khac nhau o viec co ghi du lieu hay khong.
 */
@WebMvcTest(TrackingController.class)
@Import(SecurityConfig.class)
// UploadConfig (WebMvcConfigurer) duoc @WebMvcTest nap vao va can 2 properties nay
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class TrackingControllerTest {

    private static final String DU_LIEU = "{\"loai\":\"XEM\",\"sanPhamId\":5}";

    @Autowired MockMvc mvc;

    // Phu thuoc cua TrackingController
    @MockitoBean TrackingService trackingService;
    // Phu thuoc cua SecurityConfig va cac @ControllerAdvice (header gio hang, menu)
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    @Test
    @DisplayName("Guest gửi sự kiện -> 204, ghi nhận không gắn khách hàng (khachHangId = null)")
    void guestGhiSuKien() throws Exception {
        mvc.perform(post("/tracking/su-kien").with(csrf()).param("duLieu", DU_LIEU))
                .andExpect(status().isNoContent());

        verify(trackingService).ghiTuClient(eq(DU_LIEU), isNull(), anyString());
    }

    @Test
    @DisplayName("Khách đã tắt theo dõi (cookie at_tracking=tat) -> 204 nhưng không ghi gì")
    void khachTatTheoDoi() throws Exception {
        mvc.perform(post("/tracking/su-kien").with(csrf()).param("duLieu", DU_LIEU)
                        .cookie(new Cookie(TrackingController.COOKIE_TAT, TrackingController.GIA_TRI_TAT)))
                .andExpect(status().isNoContent());

        verifyNoInteractions(trackingService);
    }

    @Test
    @DisplayName("Cookie at_tracking có giá trị khác 'tat' -> vẫn ghi bình thường")
    void cookieGiaTriKhacVanGhi() throws Exception {
        mvc.perform(post("/tracking/su-kien").with(csrf()).param("duLieu", DU_LIEU)
                        .cookie(new Cookie(TrackingController.COOKIE_TAT, "bat")))
                .andExpect(status().isNoContent());

        verify(trackingService).ghiTuClient(eq(DU_LIEU), isNull(), anyString());
    }

    @Test
    @DisplayName("Dữ liệu đúng 8000 ký tự vẫn ghi, 8001 ký tự bị bỏ qua (chống spam payload lớn)")
    void gioiHanDoDaiDuLieu() throws Exception {
        var du8000 = "x".repeat(8000);
        mvc.perform(post("/tracking/su-kien").with(csrf()).param("duLieu", du8000)).andExpect(status().isNoContent());
        verify(trackingService).ghiTuClient(eq(du8000), isNull(), anyString());

        mvc.perform(post("/tracking/su-kien").with(csrf()).param("duLieu", "x".repeat(8001)))
                .andExpect(status().isNoContent());
        // van chi co dung 1 lan ghi (lan 8000 ky tu)
        verify(trackingService).ghiTuClient(anyString(), isNull(), anyString());
    }

    @Test
    @DisplayName("Thiếu tham số duLieu -> 400")
    void thieuDuLieu() throws Exception {
        mvc.perform(post("/tracking/su-kien").with(csrf())).andExpect(status().isBadRequest());
        verifyNoInteractions(trackingService);
    }

    @Test
    @DisplayName("Thiếu CSRF token -> 403, không ghi")
    void thieuCsrf() throws Exception {
        mvc.perform(post("/tracking/su-kien").param("duLieu", DU_LIEU)).andExpect(status().isForbidden());
        verifyNoInteractions(trackingService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Admin không bị theo dõi hành vi mua sắm -> 403")
    void adminBiChan() throws Exception {
        mvc.perform(post("/tracking/su-kien").with(csrf()).param("duLieu", DU_LIEU))
                .andExpect(status().isForbidden());
        verifyNoInteractions(trackingService);
    }
}
