package fit.iuh.smartphone.controller.khachhang.dathang;

import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.service.khachhang.atpay.AtPayService;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import fit.iuh.smartphone.service.khachhang.dathang.KhuyenMaiService;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CheckoutControllerTest {
    @Mock GioHangService gioHangService;
    @Mock DatHangService datHangService;
    @Mock KhuyenMaiService khuyenMaiService;
    @Mock AtPayService atPayService;
    @Mock DiaChiGiaoHangRepository diaChiRepository;
    @Mock HttpSession session;
    @InjectMocks CheckoutController controller;

    @Test void moCheckoutKhiGioTrong() {
        when(gioHangService.layGioDaChon(session)).thenReturn(Map.of());
        when(gioHangService.trong(session)).thenReturn(true);
        var ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/", controller.trangDatHang(null, session, new ExtendedModelMap(), ra));
        assertTrue(ra.getFlashAttributes().containsKey("error"));
    }

    @Test void moCheckoutKhiGioConHangNhungChuaChon() {
        when(gioHangService.layGioDaChon(session)).thenReturn(Map.of());
        when(gioHangService.trong(session)).thenReturn(false);
        assertEquals("redirect:/cart", controller.trangDatHang(null, session, new ExtendedModelMap(), new RedirectAttributesModelMap()));
    }

    @Test void muaNgayKhiKhongCoSanPham() {
        when(gioHangService.layMuaNgay(session)).thenReturn(Map.of());
        var ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/", controller.trangMuaNgay(null, session, new ExtendedModelMap(), ra));
        assertTrue(ra.getFlashAttributes().containsKey("error"));
    }
}
