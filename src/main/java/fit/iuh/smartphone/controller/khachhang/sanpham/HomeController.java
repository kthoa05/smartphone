package fit.iuh.smartphone.controller.khachhang.sanpham;

import fit.iuh.smartphone.config.hethong.GoiYProperties;
import fit.iuh.smartphone.dto.khachhang.sanpham.ChipLoc;
import fit.iuh.smartphone.dto.khachhang.sanpham.LocSanPhamForm;
import fit.iuh.smartphone.entity.sanpham.PhanLoaiSanPham;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.sanpham.CatalogService;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Trang chủ + tìm kiếm / lọc sản phẩm cho Guest + Customer.
 * "/" và "/products" dùng chung 1 view (shop/home); "/" không có điều kiện thì hiện hero + thanh hãng.
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private static final int PAGE_SIZE = 12;

    private final CatalogService catalogService;
    private final TrackingService trackingService;
    private final GoiYSanPhamService goiYSanPhamService;
    private final GoiYProperties goiYProps;

    @GetMapping("/")
    public String home(@ModelAttribute("boLoc") LocSanPhamForm loc, BindingResult br,
                       @AuthenticationPrincipal TaiKhoanPrincipal user, HttpSession session, Model model) {
        var vuaXem = trackingService.sanPhamVuaXem(user == null ? null : user.getId(), session.getId());
        var goiY = goiYSanPhamService.coTheThich(vuaXem, goiYProps.getSoTrangChu());
        model.addAttribute("tieuDeGoiY", goiY.isEmpty() ? "Sản phẩm bán chạy" : "Có thể bạn thích");
        model.addAttribute("coTheThich", goiY.isEmpty() ? goiYSanPhamService.banChay(goiYProps.getSoTrangChu()) : goiY);
        return hienThi(loc, true, model);
    }

    @GetMapping("/products")
    public String products(@ModelAttribute("boLoc") LocSanPhamForm loc, BindingResult br, Model model) {
        return hienThi(loc, false, model);
    }

    // BindingResult nhận lỗi bind (vd page=abc) để không bị 400; field lỗi giữ giá trị mặc định.
    private String hienThi(LocSanPhamForm loc, boolean trangChu, Model model) {
        loc.chuanHoa();
        var kq = catalogService.timKiem(loc, PAGE_SIZE);
        var trang = kq.trang();

        model.addAttribute("sanPhams", trang.getContent());
        model.addAttribute("trang", trang);
        model.addAttribute("dsTrang", cuaSoTrang(trang.getNumber(), trang.getTotalPages()));
        model.addAttribute("kq", kq);
        model.addAttribute("keyword", loc.getKeyword());       // giữ chữ trong ô tìm trên navbar
        var q = loc.queryString(null, null);
        model.addAttribute("qs", q.isEmpty() ? "" : q + "&"); // query giữ bộ lọc khi chuyển trang (đã có & cuối)
        model.addAttribute("chips", taoChip(loc, kq.tenDanhMuc()));
        model.addAttribute("hienHero", trangChu && !loc.coLoc() && loc.sortLaMacDinh());
        model.addAttribute("dangLoc", loc.coLoc());
        return "shop/home";
    }

    /**
     * Các số trang cần hiện (chỉ số 0-based); -1 = dấu "...". Vd 10 trang, đang ở trang 5: 1 ... 4 5 6 ... 10.
     */
    static List<Integer> cuaSoTrang(int hienTai, int tong) {
        var kq = new ArrayList<Integer>();
        if (tong <= 7) {
            for (int i = 0; i < tong; i++) {
                kq.add(i);
            }
            return kq;
        }
        int tu = Math.max(1, hienTai - 1);
        int den = Math.min(tong - 2, hienTai + 1);
        // Ở đầu / cuối lấy thêm 1 trang để luôn đủ 7 ô, thanh phân trang không đổi độ rộng
        if (hienTai <= 2) {
            tu = 1;
            den = 4;
        } else if (hienTai >= tong - 3) {
            tu = tong - 5;
            den = tong - 2;
        }
        kq.add(0);
        if (tu > 1) {
            kq.add(-1);
        }
        for (int i = tu; i <= den; i++) {
            kq.add(i);
        }
        if (den < tong - 2) {
            kq.add(-1);
        }
        kq.add(tong - 1);
        return kq;
    }

    /** Các thẻ điều kiện đang áp dụng; bấm X để bỏ đúng điều kiện đó. */
    private List<ChipLoc> taoChip(LocSanPhamForm f, String tenDanhMuc) {
        var chips = new ArrayList<ChipLoc>();
        if (!f.getKeyword().isEmpty()) chips.add(chip("Từ khóa: " + f.getKeyword(), f, "keyword", null));
        for (var b : f.getBrand()) chips.add(chip(b, f, "brand", b));
        for (var p : f.getPhanLoai()) {
            try {
                chips.add(chip(CatalogService.nhanPhanLoai(
                        PhanLoaiSanPham.valueOf(p.toUpperCase())), f, "phanLoai", p));
            } catch (IllegalArgumentException ignored) {
                // giá trị lạ -> bỏ qua
            }
        }
        if (!f.getRam().isEmpty()) chips.add(chip("RAM " + f.getRam(), f, "ram", null));
        if (!f.getRom().isEmpty()) chips.add(chip("ROM " + f.getRom(), f, "rom", null));
        if (!f.getGiaTu().isEmpty() || !f.getGiaDen().isEmpty()) {
            var tu = f.getGiaTu().isEmpty() ? "0" : f.getGiaTu();
            var den = f.getGiaDen().isEmpty() ? "∞" : f.getGiaDen();
            chips.add(chip("Giá " + tu + " - " + den + " triệu", f, "gia", null));
        }
        if (f.isConHang()) chips.add(chip("Còn hàng", f, "conHang", null));
        if (f.isGiamGia()) chips.add(chip("Đang giảm giá", f, "giamGia", null));
        if (f.getDm() != null) {
            chips.add(chip("Danh mục: " + (tenDanhMuc != null ? tenDanhMuc : f.getDm()), f, "dm", null));
        }
        return chips;
    }

    private ChipLoc chip(String nhan, LocSanPhamForm f, String loai, String giaTri) {
        var q = f.queryString(loai, giaTri);
        return new ChipLoc(nhan, q.isEmpty() ? "/products" : "/products?" + q);
    }
}