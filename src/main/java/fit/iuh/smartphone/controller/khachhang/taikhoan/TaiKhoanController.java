package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.controller.chung.IpUtils;
import fit.iuh.smartphone.dto.khachhang.taikhoan.DoiMatKhauForm;
import fit.iuh.smartphone.dto.khachhang.taikhoan.HoSoForm;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.TransactionException;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Ho so tai khoan khach hang (dac ta 2.3.1). Bam vao ten o goc phai header de vao. */
@Controller
@RequestMapping("/tai-khoan")
@RequiredArgsConstructor
public class TaiKhoanController {

    private static final Logger log = LoggerFactory.getLogger(TaiKhoanController.class);

    private final HoSoService hoSoService;
    private final DoiTraProperties doiTraProperties;

    @GetMapping
    public String trangTaiKhoan() {
        return "redirect:/tai-khoan/ho-so";
    }

    @GetMapping("/ho-so")
    public String xemHoSo(@AuthenticationPrincipal TaiKhoanPrincipal user, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("cheDoSua", false);
        return "account/profile";
    }

    /** Chinh sach doi tra / bao hanh: so ngay va gioi han tep lay tu app.doi-tra.* (khong ghi cung tren trang). */
    @GetMapping("/chinh-sach-bao-hanh")
    public String chinhSachBaoHanh(@AuthenticationPrincipal TaiKhoanPrincipal user, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("gioiHan", doiTraProperties);
        return "account/warranty-policy";
    }

    @GetMapping("/ho-so/chinh-sua")
    public String suaHoSo(@AuthenticationPrincipal TaiKhoanPrincipal user, Model model) {
        return hienForm(user, hoSoService.taoForm(user.getId()), 0, model);
    }

    @PostMapping("/ho-so")
    public String luuHoSo(@AuthenticationPrincipal TaiKhoanPrincipal user,
                          @Valid @ModelAttribute("form") HoSoForm form, BindingResult br,
                          HttpServletRequest request, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return hienForm(user, form, soTruongLoi(br), model);
        }
        try {
            if (!hoSoService.capNhat(user.getId(), form, IpUtils.ipKhach(request))) {
                ra.addFlashAttribute("toast", "Không có thông tin nào được cập nhật");
                return "redirect:/tai-khoan/ho-so";
            }
            ra.addFlashAttribute("message", "Đã cập nhật hồ sơ tài khoản");
            return "redirect:/tai-khoan/ho-so";
        } catch (NghiepVuException e) {
            br.rejectValue("soDienThoai", "trung", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            // 2 nguoi cung luc doi sang 1 SDT: UNIQUE so_dien_thoai chan lai
            br.rejectValue("soDienThoai", "trung", "Số điện thoại đã được dùng cho tài khoản khác");
        } catch (DataAccessException | TransactionException e) {
            log.error("Luu ho so that bai, tai khoan {}", user.getId(), e);
            model.addAttribute("loiHeThong", true);
        }
        return hienForm(user, form, soTruongLoi(br), model);
    }

    @GetMapping("/doi-mat-khau")
    public String trangDoiMatKhau(@AuthenticationPrincipal TaiKhoanPrincipal user, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("form", new DoiMatKhauForm());
        return "account/change-password";
    }

    @PostMapping("/doi-mat-khau")
    public String doiMatKhau(@AuthenticationPrincipal TaiKhoanPrincipal user,
                             @Valid @ModelAttribute("form") DoiMatKhauForm form, BindingResult br,
                             HttpServletRequest request, Model model, RedirectAttributes ra) {
        if (!br.hasFieldErrors("matKhauMoi") && !br.hasFieldErrors("nhapLaiMatKhauMoi")) {
            if (!form.getMatKhauMoi().equals(form.getNhapLaiMatKhauMoi())) {
                br.rejectValue("nhapLaiMatKhauMoi", "khop", "Mật khẩu nhập lại không khớp");
            } else if (form.getMatKhauMoi().equals(form.getMatKhauHienTai())) {
                br.rejectValue("matKhauMoi", "trung", "Mật khẩu mới phải khác mật khẩu hiện tại");
            }
        }
        if (!br.hasErrors()) {
            try {
                hoSoService.doiMatKhau(user.getId(), form.getMatKhauHienTai(), form.getMatKhauMoi(), IpUtils.ipKhach(request));
                ra.addFlashAttribute("message", "Đã đổi mật khẩu. Lần đăng nhập sau hãy dùng mật khẩu mới.");
                return "redirect:/tai-khoan/ho-so";
            } catch (NghiepVuException e) {
                br.rejectValue("matKhauHienTai", "sai", e.getMessage());
            }
        }
        // Khong tra lai mat khau da nhap ve trinh duyet
        form.setMatKhauHienTai(null);
        form.setMatKhauMoi(null);
        form.setNhapLaiMatKhauMoi(null);
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        return "account/change-password";
    }

    /** So TRUONG bi loi (1 truong co the vi pham nhieu rang buoc). */
    private static int soTruongLoi(BindingResult br) {
        return (int) br.getFieldErrors().stream().map(FieldError::getField).distinct().count();
    }

    /** Trang chinh sua, giu nguyen du lieu da nhap (khi loi validation / loi he thong). */
    private String hienForm(TaiKhoanPrincipal user, HoSoForm form, int soLoi, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("form", form);
        model.addAttribute("soLoi", soLoi);
        model.addAttribute("cheDoSua", true);
        return "account/profile";
    }
}
