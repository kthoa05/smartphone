package fit.iuh.smartphone.dto.khachhang.taikhoan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Form chỉnh sửa hồ sơ (đặc tả 2.3.1: tên, số điện thoại) + địa chỉ giao hàng mặc định.
 * Email KHÔNG có trong form: là định danh đăng nhập, không cho sửa.
 */
@Getter
@Setter
public class HoSoForm {

    @NotBlank(message = "Vui lòng nhập họ và tên")
    @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
    private String hoTen;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại không đúng định dạng (10 số, bắt đầu bằng 0)")
    private String soDienThoai;

    @NotBlank(message = "Vui lòng nhập số nhà, tên đường")
    @Size(max = 255, message = "Tối đa 255 ký tự")
    private String diaChiCuThe;

    @NotBlank(message = "Vui lòng nhập phường / xã")
    @Size(max = 100, message = "Tối đa 100 ký tự")
    private String phuongXa;

    @NotBlank(message = "Vui lòng nhập tỉnh / thành phố")
    @Size(max = 100, message = "Tối đa 100 ký tự")
    private String tinhThanh;
}
