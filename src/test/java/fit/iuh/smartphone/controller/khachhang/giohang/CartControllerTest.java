package fit.iuh.smartphone.controller.khachhang.giohang;

import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import fit.iuh.smartphone.service.khachhang.dathang.KhuyenMaiService;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.sanpham.CatalogService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartControllerTest {
    @Mock GioHangService gioHangService;
    @Mock DatHangService datHangService;
    @Mock KhuyenMaiService khuyenMaiService;
    @Mock CatalogService catalogService;
    @Mock HttpSession session;
    @InjectMocks CartController controller;

    @Test void themSanPhamThanhCong() {
        var ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/products/12", controller.them(5L, 2, false, "/products/12", session, ra));
        verify(gioHangService).them(session, 5L, 2);
        assertEquals("Đã thêm vào giỏ hàng", ra.getFlashAttributes().get("message"));
    }

    @Test void themSanPhamThatBaiDoNghiepVu() {
        doThrow(new NghiepVuException("Sản phẩm hết hàng")).when(gioHangService).them(session, 5L, 1);
        var ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/", controller.them(5L, 1, false, null, session, ra));
        assertEquals("Sản phẩm hết hàng", ra.getFlashAttributes().get("error"));
    }

    @Test void muaNgayThanhCong() {
        when(gioHangService.layGio(session)).thenReturn(java.util.Map.of());
        assertEquals("redirect:/checkout", controller.them(5L, 1, true, null, session, new RedirectAttributesModelMap()));
        verify(gioHangService).them(session, 5L, 1);
    }

    @Test void capNhatSoLuong() {
        assertEquals("redirect:/cart", controller.capNhat(9L, 3, session, new RedirectAttributesModelMap()));
        verify(gioHangService).capNhat(session, 9L, 3);
    }

    @Test void xoaDaChonKhiChuaChonDongNao() {
        when(gioHangService.layIdDaChon(session)).thenReturn(java.util.Set.of());
        var ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/cart", controller.xoaDaChon(session, ra));
        assertEquals("Bạn chưa chọn sản phẩm nào để xóa", ra.getFlashAttributes().get("error"));
        verify(gioHangService, never()).xoaDaChon(session);
    }

    @Test void xoaTatCaGioHang() {
        var ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/cart", controller.xoaTatCa(session, ra));
        verify(gioHangService).lamTrong(session);
    }
}
