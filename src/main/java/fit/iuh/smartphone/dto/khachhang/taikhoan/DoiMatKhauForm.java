package fit.iuh.smartphone.dto.khachhang.taikhoan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form đổi mật khẩu (đặc tả 2.3.1: phải nhập đúng mật khẩu hiện tại). Độ dài giống lúc đăng ký. */
@Getter
@Setter
public class DoiMatKhauForm {

    @NotBlank(message = "Vui lòng nhập mật khẩu hiện tại")
    private String matKhauHienTai;

    @NotBlank(message = "Vui lòng nhập mật khẩu mới")
    @Size(min = 6, max = 50, message = "Mật khẩu mới từ 6 đến 50 ký tự")
    private String matKhauMoi;

    @NotBlank(message = "Vui lòng nhập lại mật khẩu mới")
    private String nhapLaiMatKhauMoi;
}
