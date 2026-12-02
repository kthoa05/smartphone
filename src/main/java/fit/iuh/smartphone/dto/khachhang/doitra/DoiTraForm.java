package fit.iuh.smartphone.dto.khachhang.doitra;

import fit.iuh.smartphone.entity.doitra.LoaiYeuCau;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * Form gửi yêu cầu đổi / trả 1 dòng đơn (đặc tả 2.3.5). Không có khachHangId / giá: suy ra từ JWT + MariaDB.
 * Đổi hàng thì bắt buộc chọn phienBanMoiId (cùng sản phẩm).
 */
@Getter
@Setter
public class DoiTraForm {

    private LoaiYeuCau loai;
    private Long chiTietId;
    private Integer soLuong = 1;
    private Long phienBanMoiId;
    private String lyDo;
    private String moTa;
    private boolean camKet;
    private List<MultipartFile> anh = new ArrayList<>();
    private MultipartFile video;

    public List<MultipartFile> anhCoNoiDung() {
        return anh == null ? List.of() : anh.stream().filter(f -> f != null && !f.isEmpty()).toList();
    }

    public boolean coVideo() {
        return video != null && !video.isEmpty();
    }
}
