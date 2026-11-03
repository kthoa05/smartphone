package fit.iuh.smartphone.controller.khachhang.xacthuc;

import fit.iuh.smartphone.dto.khachhang.xacthuc.DangKyForm;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.service.khachhang.xacthuc.TaiKhoanService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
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
    /** Spring Security luu request bi chan vi chua dang nhap vao day (ExceptionTranslationFilter). */
    private final RequestCache requestCache = new HttpSessionRequestCache();

    // ---------- Dang nhap khach hang ----------

    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email, @RequestParam String matKhau,
                        HttpServletRequest request, HttpServletResponse response) {
        try {
            var user = xacThuc(email, matKhau);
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
            return "redirect:/login?error=disabled";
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
                             HttpServletResponse response) {
        try {
            var user = xacThuc(email, matKhau);
            if (!laAdmin(user)) {
                // Tai khoan hop le nhung khong co quyen quan tri -> khong cap cookie.
                return "redirect:/admin/login?error=notadmin";
            }
            datCookieJwt(response, user);
            return "redirect:/admin";
        } catch (DisabledException e) {
            return "redirect:/admin/login?error=disabled";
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
        try {
            taiKhoanService.dangKy(form);
        } catch (IllegalArgumentException e) {
            result.reject("register", e.getMessage());
            return "auth/register";
        }
        ra.addFlashAttribute("message", "Dang ky thanh cong, moi ban dang nhap");
        return "redirect:/login?registered";
    }

    // ---------- Helpers ----------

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
