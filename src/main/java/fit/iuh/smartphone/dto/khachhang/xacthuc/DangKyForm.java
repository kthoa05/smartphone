package fit.iuh.smartphone.dto.khachhang.xacthuc;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form đăng ký tài khoản khách hàng (Guest -> Customer). */
@Getter
@Setter
public class DangKyForm {

    @NotBlank(message = "Vui long nhap ho ten")
    @Size(max = 150, message = "Toi da 150 ky tu")
    private String hoTen;

    @NotBlank(message = "Vui long nhap email")
    @Email(message = "Email khong hop le")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Vui long nhap so dien thoai")
    @Pattern(regexp = "^0\\d{9}$", message = "SDT gom 10 so, bat dau bang 0")
    private String soDienThoai;

    @NotBlank(message = "Vui long nhap mat khau")
    @Size(min = 6, max = 50, message = "Mat khau tu 6 ky tu")
    private String matKhau;

    @NotBlank(message = "Vui long nhap lai mat khau")
    private String nhapLaiMatKhau;

    // Địa chỉ giao hàng mặc định (theo đặc tả 2.2)
    @NotBlank(message = "Vui long nhap so nha / duong")
    @Size(max = 255)
    private String diaChiCuThe;

    @NotBlank(message = "Vui long nhap phuong / xa")
    @Size(max = 100)
    private String phuongXa;

    @NotBlank(message = "Vui long nhap tinh / thanh pho")
    @Size(max = 100)
    private String tinhThanh;

    public boolean matKhauKhop() {
        return matKhau != null && matKhau.equals(nhapLaiMatKhau);
    }
}
