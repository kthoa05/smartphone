package fit.iuh.smartphone.dto.quantri.sanpham;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** Form them / sua phien ban san pham (dac ta 2.4.1). Phu kien duoc bo trong RAM, dung luong. SKU trung kiem o service. */
@Getter
@Setter
public class PhienBanForm {

    private Long phienBanId;

    @NotBlank(message = "Vui lòng nhập mã SKU")
    @Size(max = 50, message = "SKU tối đa 50 ký tự")
    @Pattern(regexp = "^[A-Za-z0-9_-]*$", message = "SKU chỉ gồm chữ, số, dấu - và _")
    private String sku;

    @NotBlank(message = "Vui lòng nhập màu sắc")
    @Size(max = 50, message = "Màu sắc tối đa 50 ký tự")
    private String mauSac;

    @Size(max = 20, message = "RAM tối đa 20 ký tự")
    private String ram;

    @Size(max = 20, message = "Dung lượng tối đa 20 ký tự")
    private String dungLuong;

    @NotNull(message = "Vui lòng nhập giá")
    @DecimalMin(value = "1000", message = "Giá tối thiểu 1.000₫")
    private BigDecimal gia;

    @DecimalMin(value = "0", message = "Giá khuyến mãi không được âm")
    private BigDecimal giaGiam;

    @NotNull(message = "Vui lòng nhập số lượng tồn kho")
    @Min(value = 0, message = "Tồn kho không được âm")
    private Integer soLuongTon;

    private boolean dangBan;

    /** Kiem tra cheo 2 truong: gia khuyen mai phai thap hon gia goc. */
    @AssertTrue(message = "Giá khuyến mãi phải thấp hơn giá gốc")
    public boolean isGiaGiamHopLe() {
        return giaGiam == null || gia == null || giaGiam.compareTo(gia) < 0;
    }
}
