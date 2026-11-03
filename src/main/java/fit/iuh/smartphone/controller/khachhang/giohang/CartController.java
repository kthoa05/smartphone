package fit.iuh.smartphone.controller.khachhang.giohang;

import fit.iuh.smartphone.dto.khachhang.giohang.DongGioHang;
import fit.iuh.smartphone.dto.khachhang.sanpham.SanPhamCardView;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import fit.iuh.smartphone.service.khachhang.dathang.KhuyenMaiService;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.sanpham.CatalogService;
import jakarta.servlet.http.HttpSession;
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

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Gio hang (Guest + Customer, luu Session). Trang gio rieng chua lam: gio duoc xem / sua ngay tren trang dat hang.
 */
@Controller
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final GioHangService gioHangService;
    private final DatHangService datHangService;
    private final KhuyenMaiService khuyenMaiService;
    private final CatalogService catalogService;

    // ---------- Xem gio ----------

    @GetMapping
    public String xemGio(@AuthenticationPrincipal TaiKhoanPrincipal user, HttpSession session, Model model) {
        var dongs = gioHangService.layDong(session);                  // tat ca dong trong gio (hien thi)
        var daChonIds = gioHangService.layIdDaChon(session);          // cac dong dang tich chon
        var dongsChon = dongs.stream().filter(d -> daChonIds.contains(d.phienBanId())).toList();
        var khach = user == null ? null : datHangService.layKhach(user.getId());

        // Guest khong ap duoc ma (can hang thanh vien / sinh vien / lich su don) nen bo qua ma.
        var ma = khach == null ? null : gioHangService.layMa(session);
        // Tien / ma giam gia / phi ship chi tinh tren cac dong DA CHON
        var tomTat = datHangService.tinhTomTat(khach, dongsChon, ma);
        if (ma != null && tomTat.loiKhuyenMai() != null) {
            // Gio doi (xoa bot san pham...) lam ma het du dieu kien -> go ma va bao ro ly do.
            gioHangService.boMa(session);
            model.addAttribute("error", tomTat.loiKhuyenMai() + " — mã đã được gỡ khỏi giỏ hàng");
            ma = null;
        }

        model.addAttribute("dongs", dongs);
        model.addAttribute("daChonIds", daChonIds);
        model.addAttribute("soDaChon", dongsChon.size());
        model.addAttribute("chonHet", !dongs.isEmpty() && dongsChon.size() == dongs.size());
        model.addAttribute("tomTat", tomTat);
        model.addAttribute("daDangNhap", khach != null);
        model.addAttribute("maDangDung", ma);
        model.addAttribute("goiYMa", khach == null ? List.of() : khuyenMaiService.goiYChoKhach(khach));
        model.addAttribute("goiYSanPham", goiYSanPham(dongs));
        return "shop/cart";
    }

    /** San pham goi y (chua co trong gio) de them nhanh. */
    private List<SanPhamCardView> goiYSanPham(List<DongGioHang> dongs) {
        Set<Long> daCo = dongs.stream().map(DongGioHang::sanPhamId).collect(Collectors.toSet());
        return catalogService.trangSanPhamDangBan(0, 12).getContent().stream()
                .filter(sp -> !daCo.contains(sp.id()) && sp.conHang())
                .limit(4)
                .toList();
    }
    /** Them 1 phien ban (dung cho trang chi tiet san pham khi co chon phien ban). */
    @PostMapping("/them")
    public String them(@RequestParam Long phienBanId, @RequestParam(defaultValue = "1") int soLuong,
                       @RequestParam(defaultValue = "false") boolean muaNgay,
                       @RequestParam(required = false) String quayLai,
                       HttpSession session, RedirectAttributes ra) {
        try {
            if (muaNgay) {
                if (!gioHangService.layGio(session).containsKey(phienBanId)) {
                    gioHangService.them(session, phienBanId, soLuong);
                }
                return "redirect:/checkout";
            }
            gioHangService.them(session, phienBanId, soLuong);
            ra.addFlashAttribute("message", "Đã thêm vào giỏ hàng");
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return quayLai != null && quayLai.matches("/products/\\d+") ? "redirect:" + quayLai : "redirect:/";
    }
    /**
     * "Them vao gio" tu the san pham (chua co trang chi tiet): them 1 phien ban con hang re nhat.
     * ve=cart -> quay lai trang gio, mac dinh quay lai trang chu dung trang dang xem.
     */
    @PostMapping("/them-nhanh/{sanPhamId}")
    public String themNhanh(@PathVariable Long sanPhamId, @RequestParam(defaultValue = "home") String ve,
                            @RequestParam(defaultValue = "0") int trang, HttpSession session, RedirectAttributes ra) {
        try {
            gioHangService.themNhanh(session, sanPhamId);
            ra.addFlashAttribute("message", "Đã thêm vào giỏ hàng");
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "cart".equals(ve) ? "redirect:/cart" : "redirect:/?page=" + Math.max(trang, 0);
    }

    /** "Mua ngay" tu the san pham -> sang trang dat hang rieng, khong qua gio (Guest se bi yeu cau dang nhap). */
    @PostMapping("/mua-ngay/{sanPhamId}")
    public String muaNgay(@PathVariable Long sanPhamId, HttpSession session, RedirectAttributes ra) {
        try {
            gioHangService.muaNgay(session, sanPhamId);
            return "redirect:/checkout/mua-ngay";
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/";
        }
    }
// ---------- Sua / xoa ----------

    /** Dat so luong moi cho 1 dong (nut +/-); <= 0 thi xoa dong. */
    @PostMapping("/cap-nhat")
    public String capNhat(@RequestParam Long phienBanId, @RequestParam int soLuong,
                          HttpSession session, RedirectAttributes ra) {
        try {
            gioHangService.capNhat(session, phienBanId, soLuong);
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/xoa")
    public String xoa(@RequestParam Long phienBanId, HttpSession session, RedirectAttributes ra) {
        gioHangService.xoa(session, phienBanId);
        ra.addFlashAttribute("message", "Đã xóa sản phẩm khỏi giỏ hàng");
        return "redirect:/cart";
    }

    /** Tich / bo tich 1 san pham (checkbox: khong tich thi khong gui tham so chon -> false). */
    @PostMapping("/chon")
    public String chon(@RequestParam Long phienBanId, @RequestParam(defaultValue = "false") boolean chon,
                       HttpSession session) {
        gioHangService.datChon(session, phienBanId, chon);
        return "redirect:/cart";
    }

    @PostMapping("/chon-tat-ca")
    public String chonTatCa(@RequestParam(defaultValue = "false") boolean chon, HttpSession session) {
        gioHangService.chonTatCa(session, chon);
        return "redirect:/cart";
    }

    /** "Xoa muc da chon": chi xoa cac dong dang tich chon. */
    @PostMapping("/xoa-da-chon")
    public String xoaDaChon(HttpSession session, RedirectAttributes ra) {
        if (gioHangService.layIdDaChon(session).isEmpty()) {
            ra.addFlashAttribute("error", "Bạn chưa chọn sản phẩm nào để xóa");
        } else {
            gioHangService.xoaDaChon(session);
            ra.addFlashAttribute("message", "Đã xóa các sản phẩm đã chọn");
        }
        return "redirect:/cart";
    }

    @PostMapping("/xoa-tat-ca")
    public String xoaTatCa(HttpSession session, RedirectAttributes ra) {
        gioHangService.lamTrong(session);
        ra.addFlashAttribute("message", "Đã xóa toàn bộ giỏ hàng");
        return "redirect:/cart";
    }

    // ---------- Ma giam gia (chi Customer) ----------

    @PostMapping("/ma")
    public String apMa(@AuthenticationPrincipal TaiKhoanPrincipal user, @RequestParam String ma,
                       HttpSession session, RedirectAttributes ra) {
        if (user == null) {
            ra.addFlashAttribute("error", "Vui lòng đăng nhập để dùng mã giảm giá");
            return "redirect:/cart";
        }
        if (ma.isBlank()) {
            ra.addFlashAttribute("error", "Vui lòng nhập mã giảm giá");
            return "redirect:/cart";
        }
        var dongsChon = gioHangService.taoDong(gioHangService.layGioDaChon(session));
        if (dongsChon.isEmpty()) {
            ra.addFlashAttribute("error", "Hãy tích chọn sản phẩm trước khi áp dụng mã giảm giá");
            return "redirect:/cart";
        }
        var khach = datHangService.layKhach(user.getId());
        var tomTat = datHangService.tinhTomTat(khach, dongsChon, ma);
        if (tomTat.loiKhuyenMai() != null) {
            ra.addFlashAttribute("error", tomTat.loiKhuyenMai());
        } else {
            gioHangService.datMa(session, ma);
            ra.addFlashAttribute("message", "Đã áp dụng mã " + tomTat.khuyenMai().getMaKhuyenMai());
        }
        return "redirect:/cart";
    }

    @PostMapping("/bo-ma")
    public String boMa(HttpSession session) {
        gioHangService.boMa(session);
        return "redirect:/cart";
    }
}