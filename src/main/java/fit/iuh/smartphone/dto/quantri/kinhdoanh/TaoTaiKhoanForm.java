package fit.iuh.smartphone.dto.quantri.kinhdoanh;

import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Form admin tao tai khoan. Trung email / SDT kiem o service.
 * Khong cho chon hang: khach moi luon vao hang thap nhat, hang tu tinh theo chi tieu (dac ta 2.3.6).
 */
@Getter
@Setter
public class TaoTaiKhoanForm {

    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    private String email;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^[0-9+]{9,15}$", message = "Số điện thoại gồm 9–15 chữ số")
    private String soDienThoai;

    @NotBlank(message = "Vui lòng nhập họ tên")
    @Size(max = 150, message = "Họ tên tối đa 150 ký tự")
    private String hoTen;

    @NotBlank(message = "Vui lòng nhập mật khẩu")
    @Size(min = 8, max = 72, message = "Mật khẩu phải có 8–72 ký tự")
    private String matKhau;

    @NotNull(message = "Vui lòng chọn vai trò")
    private VaiTro vaiTro;
}
