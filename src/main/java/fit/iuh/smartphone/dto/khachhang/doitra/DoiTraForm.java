package fit.iuh.smartphone.dto.khachhang.doitra;

import fit.iuh.smartphone.entity.doitra.LoaiYeuCau;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * Form gui yeu cau doi / tra 1 dong don (dac ta 2.3.5). Khong co khachHangId / gia: suy ra tu JWT + MariaDB.
 * Doi hang thi bat buoc chon phienBanMoiId (cung san pham).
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
