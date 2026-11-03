package fit.iuh.smartphone.controller.khachhang.giohang;

import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Dua so luong san pham trong gio vao moi view (badge tren header). Khong tao session moi. */
@ControllerAdvice
@RequiredArgsConstructor
public class GioHangModelAdvice {

    private final GioHangService gioHangService;

    @ModelAttribute("soLuongGio")
    public int soLuongGio(HttpServletRequest request) {
        return gioHangService.demMatHang(request.getSession(false));
    }
}