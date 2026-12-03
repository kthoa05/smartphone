package fit.iuh.smartphone.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/**
 * Cấu hình bảo mật (Spring Security 6). Đăng nhập bằng email + JWT trong cookie HttpOnly.
 * Phân quyền theo bảng trong CLAUDE.md mục 3.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    /** Bộ băm mật khẩu BCrypt: dùng khi đăng ký (encode) và khi đăng nhập (matches, do DaoAuthenticationProvider gọi). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Lấy AuthenticationManager Spring Boot dựng sẵn (bên trong có DaoAuthenticationProvider ghép từ
     * CustomUserDetailsService + PasswordEncoder) để AuthController tự gọi authenticate() khi đăng nhập.
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /** Tạo filter đọc JWT. Không đánh @Bean để filter chỉ chạy trong chuỗi filter của Spring Security. */
    private JwtAuthenticationFilter jwtFilter() {
        return new JwtAuthenticationFilter(jwtService, userDetailsService);
    }

    /**
     * Toàn bộ luật bảo mật: bật CSRF, guest mang ROLE_GUEST, bảng phân quyền theo URL (đọc từ trên xuống, luật đầu khớp thắng),
     * chưa đăng nhập -> /login, thiếu quyền -> /403, đăng xuất POST /logout xóa cookie + session, và gắn filter JWT.
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Ép CSRF token nạp SỚM mọi request (opt-out deferred loading) để tránh lỗi
        // "Cannot create a session after the response has been committed" khi form POST
        // nằm sau điểm response buffer đã flush.
        var csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
                .csrf(c -> c.csrfTokenRequestHandler(csrfHandler))
                // Người chưa đăng nhập mang quyền ROLE_GUEST (để viết luật bằng hasRole thống nhất).
                .anonymous(a -> a.authorities("ROLE_GUEST"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/webjars/**",
                                "/favicon.ico", "/error", "/403").permitAll()
                        // Tài liệu API (springdoc): ai cũng xem được, gọi API thật vẫn theo quyền bên dưới
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/", "/products", "/products/**", "/login", "/admin/login", "/admin/quen-mat-khau", "/admin/dat-lai-mat-khau",
                                "/kich-hoat", "/kich-hoat/gui-lai").permitAll()
                        // Ảnh/video đánh giá là nội dung công khai (tên file UUID ngẫu nhiên)
                        .requestMatchers("/uploads/**").permitAll()
                        // IPN VNPay gọi server-server (không cookie): xác thực bằng chữ ký HMAC trong VnPayService
                        .requestMatchers("/thanh-toan/vnpay/ipn").permitAll()
                        .requestMatchers("/register").hasRole("GUEST")
                        // Giỏ hàng lưu Session: Guest + Customer (Admin không mua hàng)
                        .requestMatchers("/cart/**").hasAnyRole("GUEST", "CUSTOMER")
                        .requestMatchers("/chat/**", "/tracking/**").hasAnyRole("GUEST", "CUSTOMER")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/checkout/**", "/orders/**", "/tai-khoan/**").hasRole("CUSTOMER")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        // Chưa đăng nhập -> về /login ; thiếu quyền -> /403
                        .authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login"))
                        .accessDeniedPage("/403"))
                .logout(l -> l
                        .logoutUrl("/logout")                                  // POST /logout (có CSRF)
                        .deleteCookies(JwtService.COOKIE_NAME, "JSESSIONID")
                        .invalidateHttpSession(true)                           // xóa luôn giỏ hàng Session
                        .logoutSuccessUrl("/?logout"))
                // Không dùng formLogin: tự viết POST /login trong AuthController để phát JWT.
                .addFilterBefore(jwtFilter(), UsernamePasswordAuthenticationFilter.class);
        // CSRF để mặc định (bật): th:action của Thymeleaf tự chèn input _csrf.
        return http.build();
    }
}
