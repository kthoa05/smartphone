package fit.iuh.smartphone.controller.admin;

import fit.iuh.smartphone.entity.TrangThaiDonHang;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.AdminOrderService;
import fit.iuh.smartphone.service.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/don-hang")
@RequiredArgsConstructor
public class AdminDonHangController {

    private final AdminOrderService adminOrderService;

    @GetMapping
    public String danhSach(@RequestParam(required = false) TrangThaiDonHang trangThai,
                           @RequestParam(defaultValue = "0") int trang,
                           Model model) {
        model.addAttribute("trangDon", adminOrderService.danhSachDon(trangThai, trang));
        model.addAttribute("trangThaiDangChon", trangThai);
        model.addAttribute("tatCaTrangThai", TrangThaiDonHang.values());
        return "admin/orders";
    }

    @GetMapping("/{maDonHang}")
    public String chiTiet(@PathVariable String maDonHang, Model model) {
        model.addAttribute("v", adminOrderService.chiTietDon(maDonHang));
        model.addAttribute("tatCaTrangThai", TrangThaiDonHang.values());
        return "admin/order-detail";
    }

    @PostMapping("/{maDonHang}/trang-thai")
    public String doiTrangThai(@PathVariable String maDonHang,
                               @RequestParam TrangThaiDonHang trangThai,
                               @RequestParam(required = false) String ghiChu,
                               @AuthenticationPrincipal TaiKhoanPrincipal principal,
                               RedirectAttributes ra) {
        try {
            adminOrderService.doiTrangThaiDon(maDonHang, trangThai, principal.getId(), ghiChu);
            ra.addFlashAttribute("success", "Da cap nhat trang thai don hang.");
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/don-hang/{maDonHang}";
    }
}
