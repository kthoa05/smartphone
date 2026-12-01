package fit.iuh.smartphone.controller.khachhang.dathang;

import fit.iuh.smartphone.repository.donhang.ThanhToanRepository;
import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.service.khachhang.thanhtoan.VnPayService;
import org.junit.jupiter.api.DisplayName;
import org.springframework.web.server.ResponseStatusException;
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
    @Mock VnPayService vnPayService;
    @Mock ThanhToanRepository thanhToanRepository;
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

    // ===== VNPay =====

    @Test
    @DisplayName("VNPay trả về thành công -> trang đặt hàng thành công")
    void vnPayReturnThanhCong() {
        when(vnPayService.xuLyKetQua(any())).thenReturn(new VnPayService.KetQua("00", "Confirm Success", "DH261201001", true));

        assertEquals("redirect:/checkout/thanh-cong/DH261201001",
                controller.vnPayReturn(Map.of(), new RedirectAttributesModelMap()));
    }

    @Test
    @DisplayName("VNPay trả về thất bại / khách hủy -> trang chờ thanh toán kèm thông báo")
    void vnPayReturnThatBai() {
        when(vnPayService.xuLyKetQua(any())).thenReturn(new VnPayService.KetQua("00", "Confirm Success", "DH261201001", false));
        var ra = new RedirectAttributesModelMap();

        assertEquals("redirect:/checkout/cho-thanh-toan/DH261201001", controller.vnPayReturn(Map.of(), ra));
        assertTrue(ra.getFlashAttributes().containsKey("error"));
    }

    @Test
    @DisplayName("Kết quả sai chữ ký -> về trang chủ, không lộ đơn")
    void vnPayReturnSaiChuKy() {
        when(vnPayService.xuLyKetQua(any())).thenReturn(new VnPayService.KetQua("97", "Invalid Checksum", null, false));

        assertEquals("redirect:/", controller.vnPayReturn(Map.of(), new RedirectAttributesModelMap()));
    }

    @Test
    @DisplayName("Tắt chế độ giả lập -> trang cổng giả lập trả 404")
    void congGiaLapBiTatKhiChayThat() {
        when(vnPayService.laGiaLap()).thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> controller.vnPayMock(Map.of(), new ExtendedModelMap()));
    }
}
