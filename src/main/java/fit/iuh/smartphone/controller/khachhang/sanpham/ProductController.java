package fit.iuh.smartphone.controller.khachhang.sanpham;

import fit.iuh.smartphone.config.hethong.GoiYProperties;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;

/**
 * Chi tiet san pham, so sanh (toi da 3) va gui danh gia. GET cong khai (Guest xem duoc);
 * gui danh gia can dang nhap Customer da nhan hang.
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

    /** Chua co trang danh sach rieng: link thuong hieu / tim kiem tren header tam dua ve trang chu. */

    /** So sanh: /products/compare?ids=1,2,3 (&them=4 de them 1 san pham). */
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
                    // bo qua id rac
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
        // JSON phien ban cho JS chon dung luong/mau (escape '<' de khong thoat khoi the <script>)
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