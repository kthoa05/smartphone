package fit.iuh.smartphone.controller.khachhang.donhang;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.danhgia.DanhGiaService;
import fit.iuh.smartphone.service.khachhang.donhang.LichSuDonHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DonHangControllerTest {
    @Mock LichSuDonHangService lichSuDonHangService;
    @Mock DanhGiaService danhGiaService;
    @Mock HoSoService hoSoService;
    @Mock DanhGiaProperties danhGiaProperties;
    @Mock DoiTraProperties doiTraProperties;
    @Mock TaiKhoanPrincipal user;
    @Mock HttpServletRequest request;
    @InjectMocks DonHangController controller;


    @Test
    void huyDonKhongChonLyDo() {
        // Không cần mock user.getId() vì Controller chưa sử dụng đến
        var ra = new RedirectAttributesModelMap();

        assertEquals(
                "redirect:/tai-khoan/don-hang/ORD001",
                controller.huyDon(user, "ORD001", "", "", false, request, ra)
        );

        assertEquals(
                "Vui lòng chọn lý do hủy đơn",
                ra.getFlashAttributes().get("error")
        );

        verify(lichSuDonHangService, never())
                .huyDon(any(), any(), any(), any());
    }


    @Test
    void huyDonChonKhacNhungKhongNhapNoiDung() {
        var ra = new RedirectAttributesModelMap();

        assertEquals(
                "redirect:/tai-khoan/don-hang",
                controller.huyDon(user, "ORD001", "Khác", " ", true, request, ra)
        );

        assertEquals(
                "Vui lòng ghi rõ lý do hủy (tối đa 400 ký tự)",
                ra.getFlashAttributes().get("error")
        );
    }

    @Test void refreshTrangDanhGiaThanhCongThiQuayVeDaGui() {
        var model = new ExtendedModelMap();
        assertEquals("redirect:/tai-khoan/don-hang/ORD001/danh-gia/da-gui", controller.danhGiaThanhCong(user, "ORD001", model));
        verifyNoInteractions(danhGiaService);
    }
}
