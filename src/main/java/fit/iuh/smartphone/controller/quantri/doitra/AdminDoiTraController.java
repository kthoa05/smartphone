package fit.iuh.smartphone.controller.quantri.doitra;

import fit.iuh.smartphone.entity.doitra.TrangThaiYeuCau;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.quantri.donhang.AdminOrderService;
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
@RequestMapping("/admin/doi-tra")
@RequiredArgsConstructor
public class AdminDoiTraController {

    private final AdminOrderService adminOrderService;

    @GetMapping
    public String danhSach(@RequestParam(required = false) TrangThaiYeuCau trangThai,
                           @RequestParam(defaultValue = "0") int trang,
                           Model model) {
        model.addAttribute("trangYeuCau", adminOrderService.danhSachYeuCau(trangThai, trang));
        model.addAttribute("trangThaiDangChon", trangThai);
        model.addAttribute("tatCaTrangThai", TrangThaiYeuCau.values());
        return "admin/returns";
    }

    @GetMapping("/{maYeuCau}")
    public String chiTiet(@PathVariable String maYeuCau, Model model) {
        model.addAttribute("v", adminOrderService.chiTietYeuCau(maYeuCau));
        return "admin/return-detail";
    }

    @PostMapping("/{maYeuCau}/duyet")
    public String duyet(@PathVariable String maYeuCau,
                        @RequestParam(required = false) String ghiChu,
                        @AuthenticationPrincipal TaiKhoanPrincipal principal,
                        RedirectAttributes ra) {
        return xuLy(maYeuCau, ra, () -> adminOrderService.duyetYeuCau(maYeuCau, principal.getId(), ghiChu),
                "Da duyet yeu cau doi/tra.");
    }

    @PostMapping("/{maYeuCau}/tu-choi")
    public String tuChoi(@PathVariable String maYeuCau,
                         @RequestParam String lyDo,
                         @AuthenticationPrincipal TaiKhoanPrincipal principal,
                         RedirectAttributes ra) {
        return xuLy(maYeuCau, ra, () -> adminOrderService.tuChoiYeuCau(maYeuCau, principal.getId(), lyDo),
                "Da tu choi yeu cau.");
    }

    @PostMapping("/{maYeuCau}/nhan-lai")
    public String nhanLai(@PathVariable String maYeuCau,
                          @RequestParam(required = false) String ghiChu,
                          @AuthenticationPrincipal TaiKhoanPrincipal principal,
                          RedirectAttributes ra) {
        return xuLy(maYeuCau, ra, () -> adminOrderService.nhanLaiHang(maYeuCau, principal.getId(), ghiChu),
                "Da ghi nhan nhan lai hang.");
    }

    @PostMapping("/{maYeuCau}/hoan-tat")
    public String hoanTat(@PathVariable String maYeuCau,
                          @RequestParam(required = false) String ghiChu,
                          @AuthenticationPrincipal TaiKhoanPrincipal principal,
                          RedirectAttributes ra) {
        return xuLy(maYeuCau, ra, () -> adminOrderService.hoanTatYeuCau(maYeuCau, principal.getId(), ghiChu),
                "Da hoan tat yeu cau.");
    }

    private String xuLy(String maYeuCau, RedirectAttributes ra, Runnable action, String ok) {
        try {
            action.run();
            ra.addFlashAttribute("success", ok);
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/doi-tra/" + maYeuCau;
    }
}
