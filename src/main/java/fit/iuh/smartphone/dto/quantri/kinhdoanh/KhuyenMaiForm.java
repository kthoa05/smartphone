package fit.iuh.smartphone.dto.quantri.kinhdoanh;

import fit.iuh.smartphone.entity.khuyenmai.LoaiGiam;
import fit.iuh.smartphone.entity.khuyenmai.TrangThaiKhuyenMai;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Form thêm / sửa khuyến mãi (đặc tả 2.4.4). Validation định dạng ở đây (@Valid);
 * quy tắc nghiệp vụ (mã trùng, % <= 100, lượt >= đã dùng...) kiểm tiếp ở AdminBusinessService.
 */
@Getter
@Setter
public class KhuyenMaiForm {

    private Long id;

    @NotBlank(message = "Vui lòng nhập mã khuyến mãi")
    @Size(max = 50, message = "Mã khuyến mãi tối đa 50 ký tự")
    @Pattern(regexp = "^[A-Za-z0-9_-]*$", message = "Mã khuyến mãi chỉ gồm chữ, số, dấu - và _")
    private String maKhuyenMai;

    @NotBlank(message = "Vui lòng nhập tên chương trình")
    @Size(max = 200, message = "Tên chương trình tối đa 200 ký tự")
    private String tenKhuyenMai;

    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
    private String moTa;

    @NotNull(message = "Vui lòng chọn loại giảm")
    private LoaiGiam loaiGiam;

    @NotNull(message = "Vui lòng nhập giá trị giảm")
    @DecimalMin(value = "1", message = "Giá trị giảm phải lớn hơn 0")
    private BigDecimal giaTriGiam;

    @DecimalMin(value = "1", message = "Mức giảm tối đa phải lớn hơn 0")
    private BigDecimal giamToiDa;

    @NotNull(message = "Vui lòng nhập giá trị đơn tối thiểu")
    @DecimalMin(value = "0", message = "Giá trị đơn tối thiểu không được âm")
    private BigDecimal donToiThieu;

    @NotNull(message = "Vui lòng nhập tổng số lượt dùng")
    @Min(value = 1, message = "Tổng số lượt dùng tối thiểu là 1")
    private Integer soLuotToiDa;

    @NotNull(message = "Vui lòng nhập số lượt tối đa mỗi khách")
    @Min(value = 1, message = "Số lượt mỗi khách tối thiểu là 1")
    private Integer soLuotMoiKhach;

    private Integer hangToiThieuId;
    private boolean chiChoSinhVien;
    private boolean chiDonDauTien;

    @NotNull(message = "Vui lòng chọn trạng thái")
    private TrangThaiKhuyenMai trangThai;

    @NotNull(message = "Vui lòng chọn thời gian bắt đầu")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime ngayBatDau;

    @NotNull(message = "Vui lòng chọn thời gian kết thúc")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime ngayKetThuc;

    /** Bỏ trống = áp dụng toàn bộ sản phẩm. */
    private List<Long> sanPhamIds;
}
