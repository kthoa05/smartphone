package fit.iuh.smartphone.security;

import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Principal cho Spring Security, bọc TaiKhoan.
 * username = email. Authority = ROLE_ADMIN / ROLE_CUSTOMER.
 * Không giữ mật khẩu hash sau khi xác thực xong (chỉ dùng lúc login).
 */
@Getter
public class TaiKhoanPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String hoTen;
    private final String matKhauHash;
    private final boolean dangNhapDuoc;
    private final Collection<? extends GrantedAuthority> authorities;

    /**
     * Chép các thông tin cần cho bảo mật từ entity TaiKhoan: id, email, họ tên, chuỗi băm mật khẩu,
     * được phép đăng nhập hay không (đã kích hoạt + HOAT_DONG) và quyền ROLE_ + vai_tro (ROLE_CUSTOMER / ROLE_ADMIN).
     */
    public TaiKhoanPrincipal(TaiKhoan tk) {
        this.id = tk.getId();
        this.email = tk.getEmail();
        this.hoTen = tk.getHoTen();
        this.matKhauHash = tk.getMatKhauHash();
        this.dangNhapDuoc = tk.isDangNhapDuoc();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + tk.getVaiTro().name()));
    }

    @Override
    public String getPassword() {
        return matKhauHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    /** enabled = đã kích hoạt && chưa bị Admin khóa (BI_KHOA). */
    @Override
    public boolean isEnabled() {
        return dangNhapDuoc;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }
}
