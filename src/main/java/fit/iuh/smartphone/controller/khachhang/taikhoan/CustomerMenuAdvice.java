package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Nap menu tu MariaDB cho cac trang khach (bao gom navbar dung chung). */
@ControllerAdvice
@RequiredArgsConstructor
public class CustomerMenuAdvice {

    private final CustomerMenuService customerMenuService;

    @ModelAttribute
    public void customerMenu(Model model, HttpServletRequest request) {
        // Admin khong su dung customer navbar: khong can truy van menu khi xu ly Admin.
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.equals("/admin") || path.startsWith("/admin/")) return;
        model.addAttribute("menuDanhMucs", customerMenuService.danhMucs());
        model.addAttribute("menuThuongHieus", customerMenuService.thuongHieus());
    }
}
