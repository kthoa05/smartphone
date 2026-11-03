package fit.iuh.smartphone.dto.khachhang.taikhoan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form doi mat khau (dac ta 2.3.1: phai nhap dung mat khau hien tai). Do dai giong luc dang ky. */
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
