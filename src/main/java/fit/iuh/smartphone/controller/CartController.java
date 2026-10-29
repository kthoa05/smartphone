package fit.iuh.smartphone.controller;

import fit.iuh.smartphone.service.GioHangService;
import fit.iuh.smartphone.service.NghiepVuException;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Gio hang (Guest + Customer, luu Session). Trang gio rieng chua lam: gio duoc xem / sua ngay tren trang dat hang.
 */
@Controller
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final GioHangService gioHangService;

    @GetMapping
    public String xemGio() {
        return "redirect:/checkout";
    }

    /** Them 1 phien ban (dung cho trang chi tiet san pham khi co chon phien ban). */
    @PostMapping("/them")
    public String them(@RequestParam Long phienBanId, @RequestParam(defaultValue = "1") int soLuong,
                       HttpSession session, RedirectAttributes ra) {
        try {
            gioHangService.them(session, phienBanId, soLuong);
            ra.addFlashAttribute("message", "Đã thêm vào giỏ hàng");
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/";
    }

    /** "Mua ngay" tu the san pham -> them vao gio roi sang trang dat hang (Guest se bi yeu cau dang nhap). */
    @PostMapping("/mua-ngay/{sanPhamId}")
    public String muaNgay(@PathVariable Long sanPhamId, HttpSession session, RedirectAttributes ra) {
        try {
            gioHangService.muaNgay(session, sanPhamId);
            return "redirect:/checkout";
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/";
        }
    }
}
