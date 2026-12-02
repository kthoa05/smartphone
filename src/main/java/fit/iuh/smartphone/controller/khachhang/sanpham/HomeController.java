package fit.iuh.smartphone.controller.khachhang.sanpham;

import fit.iuh.smartphone.config.hethong.GoiYProperties;
import fit.iuh.smartphone.dto.khachhang.sanpham.LocSanPhamForm;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.sanpham.GoiYSanPhamService;
import fit.iuh.smartphone.service.khachhang.theodoi.TrackingService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Trang chủ "/" cho Guest + Customer: hero + gợi ý sản phẩm + lưới sản phẩm (có thể lọc ngay trên trang chủ).
 * Danh sách / lọc sản phẩm ở "/products" nằm trong {@link ProductController}; hai trang dùng chung view qua {@link TrangDanhSachSanPham}.
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final TrangDanhSachSanPham trangDanhSach;
    private final TrackingService trackingService;
    private final GoiYSanPhamService goiYSanPhamService;
    private final GoiYProperties goiYProps;

    /**
     * BindingResult phải đứng NGAY SAU @ModelAttribute: Spring ghi lỗi gắn dữ liệu (vd page=abc, dm=xyz, conHang=maybe)
     * vào đây thay vì trả 400; trường lỗi giữ giá trị mặc định nên trang vẫn hiện. Không đọc trong thân hàm là bình thường,
     * chỉ cần khai báo — đừng xóa vì IDE báo "unused".
     */
    @GetMapping("/")
    public String home(@ModelAttribute("boLoc") LocSanPhamForm loc, BindingResult br,
                       @AuthenticationPrincipal TaiKhoanPrincipal user, HttpSession session, Model model) {
        var vuaXem = trackingService.sanPhamVuaXem(user == null ? null : user.getId(), session.getId());
        var goiY = goiYSanPhamService.coTheThich(vuaXem, goiYProps.getSoTrangChu());
        model.addAttribute("tieuDeGoiY", goiY.isEmpty() ? "Sản phẩm bán chạy" : "Có thể bạn thích");
        model.addAttribute("coTheThich", goiY.isEmpty() ? goiYSanPhamService.banChay(goiYProps.getSoTrangChu()) : goiY);
        return trangDanhSach.hienThi(loc, true, model);
    }
}
