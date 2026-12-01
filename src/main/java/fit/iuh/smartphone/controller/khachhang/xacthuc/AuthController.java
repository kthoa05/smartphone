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

/** Dang nhap (khach + admin), dang ky, dang xuat. Cap JWT qua cookie HttpOnly. */
@Controller
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TaiKhoanService taiKhoanService;
    private final KichHoatTaiKhoanService kichHoatService;
    private final GioiHanDangNhapService gioiHanDangNhap;
    /** Spring Security luu request bi chan vi chua dang nhap vao day (ExceptionTranslationFilter). */
    private final RequestCache requestCache = new HttpSessionRequestCache();

    // ---------- Dang nhap khach hang ----------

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
            // Quay lai trang dang do (vd /checkout sau khi Guest bam "Mua ngay"); gio Session giu nguyen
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

    // ---------- Dang nhap admin ----------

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
                // Tai khoan hop le nhung khong co quyen quan tri -> khong cap cookie.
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

    // ---------- Dang ky khach hang ----------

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
        // Transaction dang ky da commit -> moi tao token Redis + gui email
        kichHoatService.guiEmailKichHoat(taiKhoan);
        ra.addFlashAttribute("message", "Đăng ký thành công! Chúng tôi đã gửi email kích hoạt tới " + taiKhoan.getEmail()
                + ". Vui lòng bấm liên kết trong email trước khi đăng nhập.");
        return "redirect:/login?registered";
    }

    // ---------- Kich hoat tai khoan qua email (dac ta 2.2) ----------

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
        // Thong bao giong nhau du email co ton tai hay khong
        ra.addFlashAttribute("message", "Nếu email này thuộc một tài khoản chưa kích hoạt, chúng tôi đã gửi lại liên kết kích hoạt.");
        return "redirect:/login?resent";
    }

    // ---------- Helpers ----------

    /** Dang bi tam khoa do sai mat khau nhieu lan -> khong goi xac thuc, bao so phut con lai. */
    private boolean dangBiKhoa(String email, RedirectAttributes ra) {
        var phut = gioiHanDangNhap.phutConBiKhoa(email);
        if (phut > 0) {
            ra.addFlashAttribute("phutConKhoa", phut);
            return true;
        }
        return false;
    }

    /** Sai mat khau: tang bo dem. Tra ve true neu lan sai nay lam tai khoan bi tam khoa. */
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
                // .secure(true) // bat khi chay HTTPS
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
