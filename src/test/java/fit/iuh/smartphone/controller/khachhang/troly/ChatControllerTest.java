package fit.iuh.smartphone.controller.khachhang.troly;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.theodoi.TrackingService;
import fit.iuh.smartphone.service.khachhang.troly.DonNhapService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test tang Controller cho {@link ChatController} (tro ly AI, actor Guest + Customer).
 * Guest hoi duoc nhung bi gioi han theo IP, khong luu lich su, khong xac nhan duoc don nhap.
 * TroLyService / DonNhapService bi mock -> khong goi Gemini that.
 */
@WebMvcTest(ChatController.class)
@Import(SecurityConfig.class)
// UploadConfig (WebMvcConfigurer) duoc @WebMvcTest nap vao va can 2 properties nay
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class ChatControllerTest {

    @Autowired MockMvc mvc;

    // Phu thuoc cua ChatController
    @MockitoBean(name = "troLyService") TroLyService troLyService;
    @MockitoBean DonNhapService donNhapService;
    @MockitoBean TrackingService trackingService;
    // Phu thuoc cua SecurityConfig va cac @ControllerAdvice (header gio hang, menu)
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;

    // ===================== GUI TIN NHAN =====================

    @Nested
    @DisplayName("POST /chat/tin-nhan")
    class GuiTinNhan {

        @Test
        @DisplayName("Guest hỏi -> 200 {traLoi}; giới hạn theo IP, không lưu lịch sử")
        void guestHoiThanhCong() throws Exception {
            when(troLyService.isSanSang()).thenReturn(true);
            when(troLyService.traLoi(anyString(), eq("xin chào"), isNull())).thenReturn("Chào bạn");

            mvc.perform(post("/chat/tin-nhan").with(csrf()).param("noiDung", "  xin chào  "))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traLoi").value("Chào bạn"))
                    .andExpect(jsonPath("$.donNhap").doesNotExist());

            verify(troLyService).kiemTraLuot(startsWith("ip:"), eq(false));
            verify(troLyService, never()).luuLichSu(any(), any(), anyString(), anyString());
        }

        @Test
        @DisplayName("Trợ lý chưa cấu hình / chưa sẵn sàng -> 503, không tính lượt")
        void troLyChuaSanSang() throws Exception {
            when(troLyService.isSanSang()).thenReturn(false);

            mvc.perform(post("/chat/tin-nhan").with(csrf()).param("noiDung", "xin chào"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.loi").exists());
            verify(troLyService, never()).kiemTraLuot(anyString(), eq(false));
        }

        @Test
        @DisplayName("Tin nhắn rỗng hoặc dài quá giới hạn -> 400")
        void tinNhanKhongHopLe() throws Exception {
            when(troLyService.isSanSang()).thenReturn(true);

            mvc.perform(post("/chat/tin-nhan").with(csrf()).param("noiDung", "    "))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.loi").value("Tin nhắn cần từ 1 đến " + TroLyService.DO_DAI_TOI_DA + " ký tự"));
            mvc.perform(post("/chat/tin-nhan").with(csrf()).param("noiDung", "a".repeat(TroLyService.DO_DAI_TOI_DA + 1)))
                    .andExpect(status().isBadRequest());

            verify(troLyService, never()).traLoi(anyString(), anyString(), any());
        }

        @Test
        @DisplayName("Guest hết lượt hỏi -> 429 kèm lý do, không gọi AI")
        void hetLuot() throws Exception {
            when(troLyService.isSanSang()).thenReturn(true);
            doThrow(new NghiepVuException("Bạn đã dùng hết lượt chat, hãy đăng nhập để có thêm lượt"))
                    .when(troLyService).kiemTraLuot(anyString(), eq(false));

            mvc.perform(post("/chat/tin-nhan").with(csrf()).param("noiDung", "xin chào"))
                    .andExpect(status().isTooManyRequests())
                    .andExpect(jsonPath("$.loi").value("Bạn đã dùng hết lượt chat, hãy đăng nhập để có thêm lượt"));
            verify(troLyService, never()).traLoi(anyString(), anyString(), any());
        }

        @Test
        @DisplayName("AI lỗi bất ngờ -> 503 thông báo thân thiện, không lộ chi tiết lỗi")
        void aiLoi() throws Exception {
            when(troLyService.isSanSang()).thenReturn(true);
            when(troLyService.traLoi(anyString(), anyString(), any())).thenThrow(new IllegalStateException("gemini timeout"));

            mvc.perform(post("/chat/tin-nhan").with(csrf()).param("noiDung", "xin chào"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.loi").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("gemini"))));
        }

        @Test
        @DisplayName("Thiếu CSRF token -> 403")
        void thieuCsrf() throws Exception {
            mvc.perform(post("/chat/tin-nhan").param("noiDung", "xin chào")).andExpect(status().isForbidden());
            verifyNoInteractions(troLyService);
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Admin không dùng khung chat khách -> 403")
        void adminBiChan() throws Exception {
            mvc.perform(post("/chat/tin-nhan").with(csrf()).param("noiDung", "xin chào"))
                    .andExpect(status().isForbidden());
            verifyNoInteractions(troLyService);
        }
    }

    // ===================== LICH SU / DON NHAP =====================

    @Nested
    @DisplayName("Lịch sử chat & đơn nháp")
    class LichSuVaDonNhap {

        @Test
        @DisplayName("GET /chat/lich-su -> danh sách tin nhắn của phiên, gán vai trò khach/troLy")
        void lichSu() throws Exception {
            var cauHoi = mock(Message.class);
            when(cauHoi.getMessageType()).thenReturn(MessageType.USER);
            when(cauHoi.getText()).thenReturn("Có iPhone 15 không?");
            var traLoi = mock(Message.class);
            when(traLoi.getMessageType()).thenReturn(MessageType.ASSISTANT);
            when(traLoi.getText()).thenReturn("Dạ có ạ");
            when(troLyService.lichSu(anyString())).thenReturn(List.of(cauHoi, traLoi));

            mvc.perform(get("/chat/lich-su"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].vaiTro").value("khach"))
                    .andExpect(jsonPath("$[0].noiDung").value("Có iPhone 15 không?"))
                    .andExpect(jsonPath("$[1].vaiTro").value("troLy"));
        }

        @Test
        @DisplayName("Guest xem đơn nháp -> 204 (không có)")
        void guestKhongCoDonNhap() throws Exception {
            mvc.perform(get("/chat/don-nhap")).andExpect(status().isNoContent());
            verifyNoInteractions(donNhapService);
        }

        @Test
        @DisplayName("Guest xác nhận đơn nháp -> 401, không tạo đơn")
        void guestKhongXacNhanDuocDon() throws Exception {
            mvc.perform(post("/chat/don-nhap/xac-nhan").with(csrf()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.loi").value("Bạn cần đăng nhập để đặt hàng"));
            verifyNoInteractions(donNhapService);
            verifyNoInteractions(trackingService);
        }

        @Test
        @DisplayName("Hủy đơn nháp luôn 204")
        void huyDonNhap() throws Exception {
            mvc.perform(post("/chat/don-nhap/huy").with(csrf())).andExpect(status().isNoContent());
            verify(donNhapService).huy(anyString());
        }
    }

    private static <T> T any() {
        return org.mockito.ArgumentMatchers.any();
    }
}
