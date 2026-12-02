package fit.iuh.smartphone.controller.khachhang.xacthuc;

import fit.iuh.smartphone.dto.khachhang.xacthuc.DangKyForm;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.xacthuc.GioiHanDangNhapService;
import fit.iuh.smartphone.service.khachhang.xacthuc.KichHoatTaiKhoanService;
import fit.iuh.smartphone.service.khachhang.xacthuc.TaiKhoanService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Đăng nhập (khách + admin), đăng ký, đăng xuất. Cấp JWT qua cookie HttpOnly. */
@Controller
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TaiKhoanService taiKhoanService;
    private final KichHoatTaiKhoanService kichHoatService;
    private final GioiHanDangNhapService gioiHanDangNhap;
    /** Spring Security lưu request bị chặn vì chưa đăng nhập vào đây (ExceptionTranslationFilter). */
    private final RequestCache requestCache = new HttpSessionRequestCache();

    // ---------- Đăng nhập khách hàng ----------

    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email, @RequestParam String matKhau,
                        HttpServletRequest request, HttpServletResponse response, RedirectAttributes ra) {
        if (dangBiKhoa(email, ra)) {
            return "redirect:/login?error=locked";
        }
        try {
            var user = xacThuc(email, matKhau);
            gioiHanDangNhap.xoaDemSai(email);
            datCookieJwt(response, user);
            if (laAdmin(user)) {
                return "redirect:/admin";
            }
            // Quay lại trang đang dở (vd /checkout sau khi Guest bấm "Mua ngay"); giỏ Session giữ nguyên
            var daLuu = requestCache.getRequest(request, response);
            if (daLuu != null) {
                requestCache.removeRequest(request, response);
                return "redirect:" + daLuu.getRedirectUrl();
            }
            return "redirect:/";
        } catch (DisabledException e) {
            if (kichHoatService.chuaKichHoat(email)) {
                ra.addFlashAttribute("emailChuaKichHoat", email.trim());
                return "redirect:/login?error=inactive";
            }
            return "redirect:/login?error=disabled";
        } catch (BadCredentialsException e) {
            return ghiNhanSai(email, ra) ? "redirect:/login?error=locked" : "redirect:/login?error=bad";
        } catch (AuthenticationException e) {
            return "redirect:/login?error=bad";
        }
    }

    // ---------- Đăng nhập admin ----------

    @GetMapping("/admin/login")
    public String adminLoginPage() {
        return "auth/admin-login";
    }

    @PostMapping("/admin/login")
    public String adminLogin(@RequestParam String email, @RequestParam String matKhau,
                             HttpServletResponse response, RedirectAttributes ra) {
        if (dangBiKhoa(email, ra)) {
            return "redirect:/admin/login?error=locked";
        }
        try {
            var user = xacThuc(email, matKhau);
            gioiHanDangNhap.xoaDemSai(email);
            if (!laAdmin(user)) {
                // Tài khoản hợp lệ nhưng không có quyền quản trị -> không cấp cookie.
                return "redirect:/admin/login?error=notadmin";
            }
            datCookieJwt(response, user);
            return "redirect:/admin";
        } catch (DisabledException e) {
            return "redirect:/admin/login?error=disabled";
        } catch (BadCredentialsException e) {
            return ghiNhanSai(email, ra) ? "redirect:/admin/login?error=locked" : "redirect:/admin/login?error=bad";
        } catch (AuthenticationException e) {
            return "redirect:/admin/login?error=bad";
        }
    }

    // ---------- Đăng ký khách hàng ----------

    @GetMapping("/register")
    public String registerForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new DangKyForm());
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") DangKyForm form,
                           BindingResult result, RedirectAttributes ra) {
        if (!form.matKhauKhop()) {
            result.rejectValue("nhapLaiMatKhau", "mismatch", "Mat khau nhap lai khong khop");
        }
        if (result.hasErrors()) {
            return "auth/register";
        }
        TaiKhoan taiKhoan;
        try {
            taiKhoan = taiKhoanService.dangKy(form);
        } catch (IllegalArgumentException e) {
            result.reject("register", e.getMessage());
            return "auth/register";
        }
        // Transaction đăng ký đã commit -> mới tạo token Redis + gửi email
        kichHoatService.guiEmailKichHoat(taiKhoan);
        ra.addFlashAttribute("message", "Đăng ký thành công! Chúng tôi đã gửi email kích hoạt tới " + taiKhoan.getEmail()
                + ". Vui lòng bấm liên kết trong email trước khi đăng nhập.");
        return "redirect:/login?registered";
    }

    // ---------- Kích hoạt tài khoản qua email (đặc tả 2.2) ----------

    @GetMapping("/kich-hoat")
    public String kichHoat(@RequestParam(required = false) String token, RedirectAttributes ra) {
        try {
            kichHoatService.kichHoat(token);
            return "redirect:/login?activated";
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("loiKichHoat", e.getMessage());
            return "redirect:/login?error=activate";
        }
    }

    @PostMapping("/kich-hoat/gui-lai")
    public String guiLaiKichHoat(@RequestParam String email, RedirectAttributes ra) {
        kichHoatService.guiLai(email);
        // Thông báo giống nhau dù email có tồn tại hay không
        ra.addFlashAttribute("message", "Nếu email này thuộc một tài khoản chưa kích hoạt, chúng tôi đã gửi lại liên kết kích hoạt.");
        return "redirect:/login?resent";
    }

    // ---------- Hàm phụ ----------

    /** Đang bị tạm khóa do sai mật khẩu nhiều lần -> không gọi xác thực, báo số phút còn lại. */
    private boolean dangBiKhoa(String email, RedirectAttributes ra) {
        var phut = gioiHanDangNhap.phutConBiKhoa(email);
        if (phut > 0) {
            ra.addFlashAttribute("phutConKhoa", phut);
            return true;
        }
        return false;
    }

    /** Sai mật khẩu: tăng bộ đếm. Trả về true nếu lần sai này làm tài khoản bị tạm khóa. */
    private boolean ghiNhanSai(String email, RedirectAttributes ra) {
        var soLanConLai = gioiHanDangNhap.ghiNhanSai(email);
        if (soLanConLai == 0) {
            ra.addFlashAttribute("phutConKhoa", gioiHanDangNhap.getThoiGianKhoaPhut());
            return true;
        }
        ra.addFlashAttribute("soLanConLai", soLanConLai);
        return false;
    }

    private UserDetails xacThuc(String email, String matKhau) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, matKhau));
        return (UserDetails) auth.getPrincipal();
    }

    private boolean laAdmin(UserDetails user) {
        return user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void datCookieJwt(HttpServletResponse response, UserDetails user) {
        var cookie = ResponseCookie.from(JwtService.COOKIE_NAME, jwtService.generateToken(user))
                .httpOnly(true)
                .path("/")
                .maxAge(jwtService.getExpirationSeconds())
                .sameSite("Lax")
                // .secure(true) // bật khi chạy HTTPS
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
