package fit.iuh.smartphone.dto.khachhang.taikhoan;

import fit.iuh.smartphone.entity.taikhoan.LoaiDiaChi;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form thêm / sửa địa chỉ nhận hàng (đặc tả 2.3.1). KHÔNG có khachHangId: suy ra từ JWT. */
@Getter
@Setter
public class DiaChiForm {

    @NotBlank(message = "Vui lòng nhập họ và tên người nhận")
    @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
    private String tenNguoiNhan;

    @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại không hợp lệ (cần đủ 10 chữ số, bắt đầu bằng 0)")
    private String soDienThoai;

    @NotBlank(message = "Vui lòng chọn tỉnh / thành phố")
    @Size(max = 100, message = "Tối đa 100 ký tự")
    private String tinhThanh;

    @NotBlank(message = "Vui lòng nhập phường / xã")
    @Size(max = 100, message = "Tối đa 100 ký tự")
    private String phuongXa;

    @NotBlank(message = "Vui lòng nhập địa chỉ cụ thể")
    @Size(max = 255, message = "Tối đa 255 ký tự")
    private String diaChiCuThe;

    @NotNull(message = "Vui lòng chọn loại địa chỉ")
    private LoaiDiaChi loai = LoaiDiaChi.NHA_RIENG;

    private boolean macDinh;
}
