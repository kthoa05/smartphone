package fit.iuh.smartphone.dto.quantri.kinhdoanh;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** Form them / sua hang thanh vien (dac ta 2.4.5). Ngưỡng tang dan theo thu tu kiem o service. */
@Getter
@Setter
public class HangThanhVienForm {

    private Integer id;

    @NotBlank(message = "Vui lòng nhập mã hạng")
    @Size(max = 20, message = "Mã hạng tối đa 20 ký tự")
    private String maHang;

    @NotBlank(message = "Vui lòng nhập tên hạng")
    @Size(max = 50, message = "Tên hạng tối đa 50 ký tự")
    private String tenHang;

    @NotNull(message = "Vui lòng nhập thứ tự hạng")
    @Min(value = 0, message = "Thứ tự hạng không được âm")
    private Integer thuTu;

    @NotNull(message = "Vui lòng nhập mức chi tiêu tối thiểu")
    @DecimalMin(value = "0", message = "Mức chi tiêu tối thiểu không được âm")
    private BigDecimal tongTienToiThieu;

    @Size(max = 1000, message = "Mô tả quyền lợi tối đa 1000 ký tự")
    private String moTaQuyenLoi;
}
