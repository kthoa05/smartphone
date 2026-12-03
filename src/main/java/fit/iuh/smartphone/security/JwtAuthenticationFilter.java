package fit.iuh.smartphone.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Đọc JWT từ cookie ACCESS_TOKEN (web) hoặc header "Authorization: Bearer ..." (API),
 * hợp lệ thì đặt Authentication vào SecurityContext.
 * KHÔNG đánh dấu @Component để tránh Spring Boot đăng ký lại thành filter toàn cục (chạy 2 lần).
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    /** Không phải @Bean: SecurityConfig tự new và gắn vào chuỗi filter (tránh Spring Boot đăng ký filter này 2 lần). */
    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    /**
     * Chạy 1 lần cho MỖI request, trước các bước kiểm quyền:
     * 1. lấy token (header Bearer hoặc cookie ACCESS_TOKEN);
     * 2. kiểm chữ ký + hạn, lấy email (sub);
     * 3. nạp lại tài khoản từ DB (khóa / đổi quyền có hiệu lực ngay);
     * 4. đặt người dùng vào SecurityContextHolder để SecurityConfig, @AuthenticationPrincipal, sec:authorize dùng.
     * Token sai / hết hạn thì bỏ qua, request đi tiếp như khách (ROLE_GUEST).
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        var token = resolveToken(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                var email = jwtService.extractUsername(token);
                // Nạp lại từ DB để tài khoản bị khóa / đổi quyền có hiệu lực ngay.
                UserDetails user = userDetailsService.loadUserByUsername(email);
                if (user.isEnabled()) {
                    var auth = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(auth);
                    SecurityContextHolder.setContext(context);
                }
            } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
                // Token sai / hết hạn / tài khoản không còn: bỏ qua, request tiếp tục như khách (GUEST).
            }
        }
        chain.doFilter(request, response);
    }

    /** Tìm token: ưu tiên header "Authorization: Bearer ..." (Postman / API), không có thì đọc cookie ACCESS_TOKEN (trình duyệt). Không có trả null. */
    private String resolveToken(HttpServletRequest request) {
        var header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if (JwtService.COOKIE_NAME.equals(c.getName())) {
                    return c.getValue();
                }
            }
        }
        return null;
    }
}
