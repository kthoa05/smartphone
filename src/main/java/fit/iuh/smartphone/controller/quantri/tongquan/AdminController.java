package fit.iuh.smartphone.controller.quantri.tongquan;

import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.service.khachhang.sanpham.CatalogService;
import fit.iuh.smartphone.service.quantri.baocao.AdminReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Khu vực quản trị. Base: dashboard shell + vài KPI đọc từ DB. */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final CatalogService catalogService;
    private final KhachHangRepository khachHangRepository;
    private final ThuongHieuRepository thuongHieuRepository;
    private final DanhMucRepository danhMucRepository;
    private final AdminReportService reports;
    private final DonHangRepository donHangRepository;

    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("soSanPhamDangBan", catalogService.demSanPhamDangBan());
        model.addAttribute("soKhachHang", khachHangRepository.count());
        model.addAttribute("soThuongHieu", thuongHieuRepository.count());
        model.addAttribute("soDanhMuc", danhMucRepository.count());
        var today=java.time.LocalDate.now();
        var period=reports.period(today.minusDays(29),today,"NGAY");
        model.addAttribute("donHangKpi",reports.orders(period));
        model.addAttribute("doanhThuKpi",reports.revenue(period));
        model.addAttribute("topSanPham",reports.top(period,null,null,5));
        model.addAttribute("tatCaDonHang",donHangRepository.count());
        return "admin/dashboard";
    }
}
