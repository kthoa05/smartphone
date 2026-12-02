package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Nạp menu từ MariaDB cho các trang khách (bao gồm navbar dùng chung). */
@ControllerAdvice
@RequiredArgsConstructor
public class CustomerMenuAdvice {

    private final CustomerMenuService customerMenuService;

    @ModelAttribute
    public void customerMenu(Model model, HttpServletRequest request) {
        // Admin không sử dụng customer navbar: không cần truy vấn menu khi xử lý Admin.
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.equals("/admin") || path.startsWith("/admin/")) return;
        model.addAttribute("menuDanhMucs", customerMenuService.danhMucs());
        model.addAttribute("menuThuongHieus", customerMenuService.thuongHieus());
    }
}
