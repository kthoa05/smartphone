package fit.iuh.smartphone.dto.khachhang.danhgia;

import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * Form danh gia cac san pham trong 1 don (dac ta 2.3.4). Moi phan tu = 1 dong don.
 * Dong de trong hoan toan thi bo qua (cho phep danh gia mot phan, vd 1/2 san pham).
 */
@Getter
@Setter
public class DanhGiaForm {

    private List<Dong> dongs = new ArrayList<>();

    @Getter
    @Setter
    public static class Dong {
        private Long chiTietId;
        private Integer soSao;
        private String binhLuan;
        private List<String> tags = new ArrayList<>();
        private boolean anDanh;
        private List<MultipartFile> tepTin = new ArrayList<>();

        /** Tep thuc su duoc chon (trinh duyet gui part rong khi khong chon). */
        public List<MultipartFile> tepCoNoiDung() {
            return tepTin == null ? List.of() : tepTin.stream().filter(f -> f != null && !f.isEmpty()).toList();
        }

        public boolean trong() {
            return soSao == null && (binhLuan == null || binhLuan.isBlank())
                    && (tags == null || tags.isEmpty()) && tepCoNoiDung().isEmpty();
        }
    }
}
