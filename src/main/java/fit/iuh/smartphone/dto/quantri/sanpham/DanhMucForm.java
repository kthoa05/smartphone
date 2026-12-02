package fit.iuh.smartphone.dto.quantri.sanpham;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form them / sua danh muc (dac ta 2.4.1). Danh muc cha khong duoc la chinh no: kiem o service. */
@Getter
@Setter
public class DanhMucForm {

    private Integer id;

    @NotBlank(message = "Vui lòng nhập tên danh mục")
    @Size(max = 150, message = "Tên danh mục tối đa 150 ký tự")
    private String tenDanhMuc;

    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
    private String moTa;

    private Integer danhMucChaId;
    private boolean hienThi;
}
