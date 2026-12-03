package fit.iuh.smartphone.security;

import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Nối Spring Security với bảng tai_khoan. Đăng nhập bằng EMAIL. */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final TaiKhoanRepository taiKhoanRepository;

    /**
     * Spring Security gọi hàm này khi xác thực (DaoAuthenticationProvider) và JwtAuthenticationFilter gọi ở mỗi request.
     * Tìm tài khoản theo EMAIL (email là "username" của dự án), bọc thành TaiKhoanPrincipal.
     * Không có thì ném UsernameNotFoundException (Spring đổi thành BadCredentialsException để không lộ email nào tồn tại).
     */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        var taiKhoan = taiKhoanRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Khong tim thay tai khoan: " + email));
        return new TaiKhoanPrincipal(taiKhoan);
    }
}
