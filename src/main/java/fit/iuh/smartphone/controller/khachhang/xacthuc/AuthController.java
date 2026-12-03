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

    /** GET /login: hiện trang đăng nhập khách (templates/auth/login.html). Thông báo lỗi đọc từ ?error=... trên URL. */
    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }

    /**
     * POST /login: đăng nhập khách.
     * Đang bị khóa 5-lần-sai -> báo locked. Đúng -> xóa bộ đếm sai, đặt cookie JWT; admin về /admin,
     * khách về trang đang dở (requestCache) hoặc trang chủ. Sai -> bắt từng loại exception và redirect /login?error=...
     */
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

    /** GET /admin/login: hiện trang đăng nhập quản trị (templates/auth/admin-login.html). */
    @GetMapping("/admin/login")
    public String adminLoginPage() {
        return "auth/admin-login";
    }

    /**
     * POST /admin/login: giống đăng nhập khách nhưng chỉ cấp cookie khi tài khoản có ROLE_ADMIN.
     * Khách đăng nhập ở đây -> error=notadmin, không cấp cookie.
     */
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

    /** GET /register: hiện form đăng ký. Giữ lại form cũ nếu vừa redirect về kèm lỗi. */
    @GetMapping("/register")
    public String registerForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new DangKyForm());
        }
        return "auth/register";
    }

    /**
     * POST /register: @Valid kiểm tra form (DangKyForm), kiểm tra nhập lại mật khẩu, gọi TaiKhoanService.dangKy
     * (tạo tài khoản da_kich_hoat = false, mật khẩu BCrypt). Sau khi lưu xong mới gửi email kích hoạt rồi về /login?registered.
     */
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

    /**
     * GET /kich-hoat?token=...: link trong email. Token đúng và còn hạn -> bật da_kich_hoat, về /login?activated;
     * sai / hết hạn / đã dùng -> /login?error=activate.
     */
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

    /**
     * POST /kich-hoat/gui-lai: gửi lại email kích hoạt (tối đa 1 lần / 60 giây).
     * Luôn báo cùng một câu dù email có tồn tại hay không, để người lạ không dò được email đã đăng ký.
     */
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

    /**
     * Nhờ Spring Security kiểm tra email + mật khẩu (ProviderManager -> DaoAuthenticationProvider -> BCrypt matches).
     * Đúng trả về người dùng; sai ném AuthenticationException (BadCredentials, Disabled...).
     */
    private UserDetails xacThuc(String email, String matKhau) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, matKhau));
        return (UserDetails) auth.getPrincipal();
    }

    /** Người dùng có quyền ROLE_ADMIN không. */
    private boolean laAdmin(UserDetails user) {
        return user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    /**
     * Tạo JWT và gửi về trình duyệt qua header Set-Cookie: ACCESS_TOKEN, HttpOnly (JS không đọc được),
     * Path=/, Max-Age = hạn token, SameSite=Lax. Từ đó trình duyệt tự gửi cookie kèm mọi request.
     */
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
