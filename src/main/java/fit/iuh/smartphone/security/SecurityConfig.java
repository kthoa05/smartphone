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
 * Cau hinh bao mat (Spring Security 6). Dang nhap bang email + JWT trong cookie HttpOnly.
 * Phan quyen theo bang trong CLAUDE.md muc 3.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    private JwtAuthenticationFilter jwtFilter() {
        return new JwtAuthenticationFilter(jwtService, userDetailsService);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Ep CSRF token nap SOM moi request (opt-out deferred loading) de tranh loi
        // "Cannot create a session after the response has been committed" khi form POST
        // nam sau diem response buffer da flush.
        var csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
                .csrf(c -> c.csrfTokenRequestHandler(csrfHandler))
                // Nguoi chua dang nhap mang quyen ROLE_GUEST (de viet luat bang hasRole thong nhat).
                .anonymous(a -> a.authorities("ROLE_GUEST"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/webjars/**",
                                "/favicon.ico", "/error", "/403").permitAll()
                        // Tai lieu API (springdoc): ai cung xem duoc, goi API that van theo quyen ben duoi
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/", "/products", "/products/**", "/login", "/admin/login", "/admin/quen-mat-khau", "/admin/dat-lai-mat-khau",
                                "/kich-hoat", "/kich-hoat/gui-lai").permitAll()
                        // Anh/video danh gia la noi dung cong khai (ten file UUID ngau nhien)
                        .requestMatchers("/uploads/**").permitAll()
                        // IPN VNPay goi server-server (khong cookie): xac thuc bang chu ky HMAC trong VnPayService
                        .requestMatchers("/thanh-toan/vnpay/ipn").permitAll()
                        .requestMatchers("/register").hasRole("GUEST")
                        // Gio hang luu Session: Guest + Customer (Admin khong mua hang)
                        .requestMatchers("/cart/**").hasAnyRole("GUEST", "CUSTOMER")
                        .requestMatchers("/chat/**", "/tracking/**").hasAnyRole("GUEST", "CUSTOMER")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/checkout/**", "/orders/**", "/tai-khoan/**").hasRole("CUSTOMER")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        // Chua dang nhap -> ve /login ; thieu quyen -> /403
                        .authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login"))
                        .accessDeniedPage("/403"))
                .logout(l -> l
                        .logoutUrl("/logout")                                  // POST /logout (co CSRF)
                        .deleteCookies(JwtService.COOKIE_NAME, "JSESSIONID")
                        .invalidateHttpSession(true)                           // xoa luon gio hang Session
                        .logoutSuccessUrl("/?logout"))
                // Khong dung formLogin: tu viet POST /login trong AuthController de phat JWT.
                .addFilterBefore(jwtFilter(), UsernamePasswordAuthenticationFilter.class);
        // CSRF de mac dinh (bat): th:action cua Thymeleaf tu chen input _csrf.
        return http.build();
    }
}
