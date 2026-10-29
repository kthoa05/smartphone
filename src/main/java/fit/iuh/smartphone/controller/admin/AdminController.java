package fit.iuh.smartphone.controller.admin;

import fit.iuh.smartphone.repository.DanhMucRepository;
import fit.iuh.smartphone.repository.KhachHangRepository;
import fit.iuh.smartphone.repository.ThuongHieuRepository;
import fit.iuh.smartphone.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Khu vuc quan tri. Base: dashboard shell + vai KPI doc tu DB. */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final CatalogService catalogService;
    private final KhachHangRepository khachHangRepository;
    private final ThuongHieuRepository thuongHieuRepository;
    private final DanhMucRepository danhMucRepository;

    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("soSanPhamDangBan", catalogService.demSanPhamDangBan());
        model.addAttribute("soKhachHang", khachHangRepository.count());
        model.addAttribute("soThuongHieu", thuongHieuRepository.count());
        model.addAttribute("soDanhMuc", danhMucRepository.count());
        return "admin/dashboard";
    }
}
