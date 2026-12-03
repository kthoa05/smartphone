package fit.iuh.smartphone.controller.quantri.donhang;

import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.quantri.donhang.AdminOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/don-hang")
@RequiredArgsConstructor
public class AdminDonHangController {

    private final AdminOrderService adminOrderService;

    /** GET /admin/don-hang: danh sách đơn cho admin, lọc theo trạng thái, từ khóa (mã đơn...) và khoảng ngày, có phân trang. */
    @GetMapping
    public String danhSach(@RequestParam(required = false) TrangThaiDonHang trangThai,
                           @RequestParam(defaultValue = "0") int trang,
                           @RequestParam(defaultValue = "") String q,
                           @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate tu,
                           @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate den,
                           Model model) {
        model.addAttribute("trangDon", adminOrderService.locDon(trangThai, trang,q,tu,den));
        model.addAttribute("q",q);model.addAttribute("tu",tu);model.addAttribute("den",den);
        model.addAttribute("trangThaiDangChon", trangThai);
        model.addAttribute("tatCaTrangThai", TrangThaiDonHang.values());
        return "admin/orders";
    }

    /** GET /admin/don-hang/{ma}: chi tiết 1 đơn cho admin (mọi đơn, không giới hạn theo khách). */
    @GetMapping("/{maDonHang}")
    public String chiTiet(@PathVariable String maDonHang, Model model) {
        model.addAttribute("v", adminOrderService.chiTietDon(maDonHang));
        model.addAttribute("tatCaTrangThai", TrangThaiDonHang.values());
        return "admin/order-detail";
    }

    /**
     * POST /admin/don-hang/{ma}/trang-thai: đổi trạng thái đơn. AdminOrderService chỉ cho chuyển đúng thứ tự
     * (Chờ xác nhận -> Đã xác nhận -> Đang vận chuyển -> Đã giao, hoặc hủy), không xác nhận đơn VNPay chưa trả tiền.
     */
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
