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
 * Giỏ hàng (Guest + Customer, lưu Session). Trang giỏ riêng chưa làm: giỏ được xem / sửa ngay trên trang đặt hàng.
 */
@Controller
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final GioHangService gioHangService;
    private final DatHangService datHangService;
    private final KhuyenMaiService khuyenMaiService;
    private final CatalogService catalogService;

    // ---------- Xem giỏ ----------

    /**
     * GET /cart: trang giỏ hàng. Lấy các dòng từ Redis (giá đọc lại MariaDB), tính tiền chỉ trên các dòng ĐANG TÍCH CHỌN.
     * Mã giảm giá chỉ dùng được khi đã đăng nhập; giỏ thay đổi làm mã hết điều kiện thì tự gỡ mã và báo lý do.
     */
    @GetMapping
    public String xemGio(@AuthenticationPrincipal TaiKhoanPrincipal user, HttpSession session, Model model) {
        var dongs = gioHangService.layDong(session);                  // tất cả dòng trong giỏ (hiển thị)
        var daChonIds = gioHangService.layIdDaChon(session);          // các dòng đang tích chọn
        var dongsChon = dongs.stream().filter(d -> daChonIds.contains(d.phienBanId())).toList();
        var khach = user == null ? null : datHangService.layKhach(user.getId());

        // Guest không áp được mã (cần hạng thành viên / sinh viên / lịch sử đơn) nên bỏ qua mã.
        var ma = khach == null ? null : gioHangService.layMa(session);
        // Tiền / mã giảm giá / phí ship chỉ tính trên các dòng ĐÃ CHỌN
        var tomTat = datHangService.tinhTomTat(khach, dongsChon, ma);
        if (ma != null && tomTat.loiKhuyenMai() != null) {
            // Giỏ đổi (xóa bớt sản phẩm...) làm mã hết đủ điều kiện -> gỡ mã và báo rõ lý do.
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

    /** Sản phẩm gợi ý (chưa có trong giỏ) để thêm nhanh. */
    private List<SanPhamCardView> goiYSanPham(List<DongGioHang> dongs) {
        Set<Long> daCo = dongs.stream().map(DongGioHang::sanPhamId).collect(Collectors.toSet());
        return catalogService.trangSanPhamDangBan(0, 12).getContent().stream()
                .filter(sp -> !daCo.contains(sp.id()) && sp.conHang())
                .limit(4)
                .toList();
    }
    /**
     * Thêm 1 phiên bản vào giỏ (nút trên trang chi tiết sản phẩm). Form chỉ gửi phienBanId + soLuong (+ _csrf).
     * muaNgay=true: thêm (nếu chưa có) rồi chuyển thẳng tới /checkout.
     * Xong thì redirect (PRG) về đúng trang sản phẩm; quayLai chỉ nhận dạng /products/{số} để tránh open redirect.
     */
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
     * "Thêm vào giỏ" từ thẻ sản phẩm (chưa có trang chi tiết): thêm 1 phiên bản còn hàng rẻ nhất.
     * ve=cart -> quay lại trang giỏ, mặc định quay lại trang chủ đúng trang đang xem.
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

    /** "Mua ngay" từ thẻ sản phẩm -> sang trang đặt hàng riêng, không qua giỏ (Guest sẽ bị yêu cầu đăng nhập). */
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
// ---------- Sửa / xóa ----------

    /** Đặt số lượng mới cho 1 dòng (nút +/-); <= 0 thì xóa dòng. */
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

    /** POST /cart/xoa: xóa 1 dòng khỏi giỏ. */
    @PostMapping("/xoa")
    public String xoa(@RequestParam Long phienBanId, HttpSession session, RedirectAttributes ra) {
        gioHangService.xoa(session, phienBanId);
        ra.addFlashAttribute("message", "Đã xóa sản phẩm khỏi giỏ hàng");
        return "redirect:/cart";
    }

    /** Tích / bỏ tích 1 sản phẩm (checkbox: không tích thì không gửi tham số chon -> false). */
    @PostMapping("/chon")
    public String chon(@RequestParam Long phienBanId, @RequestParam(defaultValue = "false") boolean chon,
                       HttpSession session) {
        gioHangService.datChon(session, phienBanId, chon);
        return "redirect:/cart";
    }

    /** POST /cart/chon-tat-ca: tích / bỏ tích tất cả các dòng. */
    @PostMapping("/chon-tat-ca")
    public String chonTatCa(@RequestParam(defaultValue = "false") boolean chon, HttpSession session) {
        gioHangService.chonTatCa(session, chon);
        return "redirect:/cart";
    }

    /** "Xóa mục đã chọn": chỉ xóa các dòng đang tích chọn. */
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

    /** POST /cart/xoa-tat-ca: xóa cả giỏ (khóa Redis) và mã giảm giá đang chọn. */
    @PostMapping("/xoa-tat-ca")
    public String xoaTatCa(HttpSession session, RedirectAttributes ra) {
        gioHangService.lamTrong(session);
        ra.addFlashAttribute("message", "Đã xóa toàn bộ giỏ hàng");
        return "redirect:/cart";
    }

    // ---------- Mã giảm giá (chỉ Customer) ----------

    /**
     * POST /cart/ma: áp mã giảm giá. Cần đăng nhập và phải có dòng đang tích chọn.
     * Tính thử tiền với mã: hợp lệ thì lưu mã vào Session, không hợp lệ thì báo lý do.
     */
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

    /** POST /cart/bo-ma: bỏ mã giảm giá đang chọn. */
    @PostMapping("/bo-ma")
    public String boMa(HttpSession session) {
        gioHangService.boMa(session);
        return "redirect:/cart";
    }
}