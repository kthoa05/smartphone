package fit.iuh.smartphone.dto.khachhang.danhgia;

import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * Form đánh giá các sản phẩm trong 1 đơn (đặc tả 2.3.4). Mỗi phần tử = 1 dòng đơn.
 * Dòng để trống hoàn toàn thì bỏ qua (cho phép đánh giá một phần, vd 1/2 sản phẩm).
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

        /** Tệp thực sự được chọn (trình duyệt gửi part rỗng khi không chọn). */
        public List<MultipartFile> tepCoNoiDung() {
            return tepTin == null ? List.of() : tepTin.stream().filter(f -> f != null && !f.isEmpty()).toList();
        }

        public boolean trong() {
            return soSao == null && (binhLuan == null || binhLuan.isBlank())
                    && (tags == null || tags.isEmpty()) && tepCoNoiDung().isEmpty();
        }
    }
}
