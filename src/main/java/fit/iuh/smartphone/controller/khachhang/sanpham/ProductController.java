package fit.iuh.smartphone.controller.khachhang.sanpham;

import fit.iuh.smartphone.config.hethong.GoiYProperties;
import fit.iuh.smartphone.dto.khachhang.sanpham.LocSanPhamForm;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.sanpham.GoiYSanPhamService;
import fit.iuh.smartphone.service.khachhang.sanpham.ProductService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;

/**
 * Mọi trang dưới /products: danh sách + tìm kiếm / lọc, chi tiết, so sánh (tối đa 3) và gửi đánh giá.
 * GET công khai (Guest xem được); gửi đánh giá cần đăng nhập Customer đã nhận hàng.
 */
@Controller
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private static final int GIOI_HAN_SO_SANH = 3;

    private final ProductService productService;
    private final GoiYSanPhamService goiYSanPhamService;
    private final GoiYProperties goiYProps;
    private final ObjectMapper objectMapper;
    private final TrangDanhSachSanPham trangDanhSach;

    /**
     * Danh sách sản phẩm: /products?keyword=&brand=Apple&brand=Samsung&phanLoai=&ram=&rom=&giaTu=&giaDen=&conHang=&giamGia=&dm=&sort=&page=
     * Spring gắn query string vào {@link LocSanPhamForm}; lọc thực hiện ở CatalogService.timKiem.
     * BindingResult nhận lỗi bind (vd page=abc) để không bị 400; field lỗi giữ giá trị mặc định.
     */
    @GetMapping
    public String danhSach(@ModelAttribute("boLoc") LocSanPhamForm loc, BindingResult br, Model model) {
        return trangDanhSach.hienThi(loc, false, model);
    }

    /** So sánh: /products/compare?ids=1,2,3 (&them=4 để thêm 1 sản phẩm). */
    @GetMapping("/compare")
    public String soSanh(@RequestParam(required = false) String ids,
                         @RequestParam(required = false) Long them, Model model) {
        var danhSach = new ArrayList<Long>();
        if (ids != null) {
            for (var p : ids.split(",")) {
                try {
                    var id = Long.parseLong(p.trim());
                    if (!danhSach.contains(id)) {
                        danhSach.add(id);
                    }
                } catch (NumberFormatException ignored) {
                    // bỏ qua id rác
                }
            }
        }
        if (them != null && !danhSach.contains(them)) {
            danhSach.add(them);
        }
        var cat = new ArrayList<>(danhSach.subList(0, Math.min(GIOI_HAN_SO_SANH, danhSach.size())));
        model.addAttribute("ss", productService.soSanh(cat));
        return "shop/compare";
    }

    @GetMapping("/{id}")
    public String chiTiet(@PathVariable Long id, @RequestParam(required = false) Integer sao,
                          @AuthenticationPrincipal TaiKhoanPrincipal user, Model model) throws JsonProcessingException {
        var sp = productService.chiTiet(id, sao, user == null ? null : user.getId());
        model.addAttribute("sp", sp);
        model.addAttribute("tuongTu", goiYSanPhamService.tuongTu(id, goiYProps.getSoTuongTu()));
        // JSON phiên bản cho JS chọn dung lượng/màu (escape '<' để không thoát khỏi thẻ <script>)
        model.addAttribute("pbJson", objectMapper.writeValueAsString(sp.phienBans()).replace("<", "\\u003c"));
        return "shop/product-detail";
    }

    @PostMapping("/{id}/danh-gia")
    public String guiDanhGia(@PathVariable Long id, @RequestParam int soSao, @RequestParam String binhLuan,
                             @AuthenticationPrincipal TaiKhoanPrincipal user, RedirectAttributes ra) {
        if (user == null) {
            return "redirect:/login";
        }
        try {
            productService.guiDanhGia(user.getId(), id, soSao, binhLuan);
            ra.addFlashAttribute("message", "Cảm ơn bạn đã đánh giá sản phẩm!");
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("error", "Dòng đơn hàng này đã được đánh giá");
        }
        return "redirect:/products/" + id + "#danh-gia";
    }
}