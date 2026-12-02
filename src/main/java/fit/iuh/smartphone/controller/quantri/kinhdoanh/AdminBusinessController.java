package fit.iuh.smartphone.controller.quantri.kinhdoanh;

import fit.iuh.smartphone.dto.quantri.kinhdoanh.HangThanhVienForm;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.KhuyenMaiForm;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.TaoTaiKhoanForm;
import fit.iuh.smartphone.entity.khuyenmai.LoaiGiam;
import fit.iuh.smartphone.entity.khuyenmai.TrangThaiKhuyenMai;
import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.quantri.kinhdoanh.AdminBusinessService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.stream.Collectors;

/**
 * Admin: khuyến mãi (2.4.4), hạng thành viên (2.4.5), tài khoản (2.4.2), đánh giá (2.4.6).
 * Controller chỉ nhận request / trả view: truy vấn + nghiệp vụ nằm ở AdminBusinessService.
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminBusinessController {

    private final AdminBusinessService service;

    // ---------- Khuyến mãi ----------

    @GetMapping("/khuyen-mai")
    public String khuyenMai(@RequestParam(defaultValue = "") String q,
                            @RequestParam(required = false) TrangThaiKhuyenMai trangThai,
                            @RequestParam(defaultValue = "0") int trang, Model model) {
        model.addAttribute("trangVoucher", service.danhSachKhuyenMai(q, trangThai, trang));
        model.addAttribute("q", q);
        model.addAttribute("trangThai", trangThai);
        model.addAttribute("hangs", service.dsHang());
        model.addAttribute("sanPhams", service.dsSanPhamTheoTen());
        model.addAttribute("loais", LoaiGiam.values());
        model.addAttribute("trangThais", TrangThaiKhuyenMai.values());
        return "admin/promotions";
    }

    @PostMapping("/khuyen-mai/luu")
    public String luuKhuyenMai(@Valid @ModelAttribute KhuyenMaiForm form, BindingResult br, RedirectAttributes ra) {
        if (coLoi(br, ra)) {
            return "redirect:/admin/khuyen-mai";
        }
        return thucHien("/admin/khuyen-mai", ra, () -> service.luuKhuyenMai(form));
    }

    @PostMapping("/khuyen-mai/{id}/xoa")
    public String xoaKhuyenMai(@PathVariable Long id, RedirectAttributes ra) {
        return thucHien("/admin/khuyen-mai", ra, () -> service.xoaKhuyenMai(id));
    }

    // ---------- Hạng thành viên ----------

    @GetMapping("/hang-thanh-vien")
    public String hang(Model model) {
        var list = service.dsHang();
        var caoNhat = list.stream().max(Comparator.comparingInt(HangThanhVien::getThuTu));
        model.addAttribute("hangs", list);
        model.addAttribute("nextTierOrder", caoNhat.map(h -> h.getThuTu() + 1).orElse(1));
        model.addAttribute("maxTierThreshold", caoNhat.map(HangThanhVien::getTongTienToiThieu).orElse(BigDecimal.ZERO));
        model.addAttribute("suggestedThreshold", caoNhat.map(h -> h.getTongTienToiThieu().add(BigDecimal.ONE)).orElse(BigDecimal.ZERO));
        model.addAttribute("highestTierName", caoNhat.map(HangThanhVien::getTenHang).orElse("Chưa có"));
        return "admin/tiers";
    }

    @PostMapping("/hang-thanh-vien/luu")
    public String luuHang(@Valid @ModelAttribute HangThanhVienForm form, BindingResult br, RedirectAttributes ra) {
        if (coLoi(br, ra)) {
            return "redirect:/admin/hang-thanh-vien";
        }
        return thucHien("/admin/hang-thanh-vien", ra, () -> service.luuHang(form));
    }

    @PostMapping("/hang-thanh-vien/{id}/xoa")
    public String xoaHang(@PathVariable Integer id, RedirectAttributes ra) {
        return thucHien("/admin/hang-thanh-vien", ra, () -> service.xoaHang(id));
    }

    // ---------- Tài khoản ----------

    @GetMapping({"/tai-khoan", "/khach-hang"})
    public String taiKhoan(@RequestParam(defaultValue = "") String q,
                           @RequestParam(required = false) VaiTro vaiTro,
                           @RequestParam(required = false) TrangThaiTaiKhoan trangThai,
                           @RequestParam(required = false) Integer hangId,
                           @RequestParam(defaultValue = "0") int trang, Model model) {
        model.addAttribute("trangTaiKhoan", service.danhSachTaiKhoan(q, vaiTro, trangThai, hangId, trang));
        model.addAttribute("hangs", service.dsHang());
        model.addAttribute("roles", VaiTro.values());
        model.addAttribute("states", TrangThaiTaiKhoan.values());
        model.addAttribute("q", q);
        model.addAttribute("vaiTro", vaiTro);
        model.addAttribute("trangThai", trangThai);
        model.addAttribute("hangId", hangId);
        return "admin/accounts";
    }

    @PostMapping("/tai-khoan/tao")
    public String taoTaiKhoan(@Valid @ModelAttribute TaoTaiKhoanForm form, BindingResult br, RedirectAttributes ra) {
        if (coLoi(br, ra)) {
            return "redirect:/admin/tai-khoan";
        }
        return thucHien("/admin/tai-khoan", ra, () -> service.taoTaiKhoan(form));
    }

    /** Chỉ sửa tài khoản ADMIN; thông tin khách do khách tự cập nhật (đặc tả 2.4.2), service tự chặn. */
    @PostMapping("/tai-khoan/{id}/sua")
    public String suaTaiKhoan(@PathVariable Long id, @RequestParam String hoTen, @RequestParam String soDienThoai,
                              RedirectAttributes ra) {
        return thucHien("/admin/tai-khoan", ra, () -> service.suaTaiKhoan(id, hoTen, soDienThoai));
    }

    /** Chi tiết khách hàng: hồ sơ, địa chỉ, lịch sử đơn (đặc tả 2.4.2). */
    @GetMapping("/tai-khoan/{id}")
    public String chiTietTaiKhoan(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            var ct = service.chiTietKhachHang(id);
            model.addAttribute("khach", ct.khach());
            model.addAttribute("diaChis", ct.diaChis());
            model.addAttribute("donHangs", ct.donHangs());
            return "admin/account-detail";
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/tai-khoan";
        }
    }

    @PostMapping("/tai-khoan/{id}/khoa")
    public String khoaTaiKhoan(@PathVariable Long id, @RequestParam boolean khoa,
                               @RequestParam(defaultValue = "") String lyDo,
                               @AuthenticationPrincipal TaiKhoanPrincipal principal, RedirectAttributes ra) {
        return thucHien("/admin/tai-khoan", ra, () -> service.khoaTaiKhoan(id, principal.getId(), khoa, lyDo));
    }

    @PostMapping("/tai-khoan/{id}/mat-khau")
    public String datLaiMatKhau(@PathVariable Long id, @RequestParam String matKhau, RedirectAttributes ra) {
        return thucHien("/admin/tai-khoan", ra, () -> service.datLaiMatKhau(id, matKhau));
    }

    // ---------- Đánh giá ----------

    @GetMapping("/danh-gia")
    public String danhGia(@RequestParam(defaultValue = "") String q,
                          @RequestParam(required = false) Boolean hienThi,
                          @RequestParam(required = false) Integer sao,
                          @RequestParam(required = false) Long sanPhamId,
                          @RequestParam(defaultValue = "0") int trang, Model model) {
        model.addAttribute("trangDanhGia", service.danhSachDanhGia(q, hienThi, sao, sanPhamId, trang));
        model.addAttribute("sanPhams", service.dsSanPhamTheoTen());
        model.addAttribute("q", q);
        model.addAttribute("hienThi", hienThi);
        model.addAttribute("sao", sao);
        model.addAttribute("sanPhamId", sanPhamId);
        return "admin/reviews";
    }

    @PostMapping("/danh-gia/{id}/duyet")
    public String duyetDanhGia(@PathVariable Long id, @RequestParam boolean hienThi,
                               @RequestParam(defaultValue = "") String lyDo,
                               @AuthenticationPrincipal TaiKhoanPrincipal principal, RedirectAttributes ra) {
        return thucHien("/admin/danh-gia", ra, () -> service.duyetDanhGia(id, hienThi, lyDo, principal.getId()));
    }

    // ---------- Hàm phụ ----------

    /** Form sai định dạng (@Valid) -> gom thông báo lỗi vào flash, không gọi service. */
    private static boolean coLoi(BindingResult br, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            return false;
        }
        var thongBao = br.getAllErrors().stream()
                .map(e -> e instanceof FieldError fe && fe.isBindingFailure()
                        ? "Giá trị trường " + fe.getField() + " không hợp lệ"
                        : e.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining("; "));
        ra.addFlashAttribute("error", thongBao);
        return true;
    }

    /** Chạy thao tác, lỗi nghiệp vụ / ràng buộc CSDL -> thông báo thân thiện, luôn quay về trang danh sách. */
    private static String thucHien(String url, RedirectAttributes ra, Runnable thaoTac) {
        try {
            thaoTac.run();
            ra.addFlashAttribute("success", "Thao tác thành công.");
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("error", "Dữ liệu không thể lưu vì trùng hoặc đang được sử dụng.");
        }
        return "redirect:" + url;
    }
}
