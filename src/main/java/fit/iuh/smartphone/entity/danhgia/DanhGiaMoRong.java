package fit.iuh.smartphone.entity.danhgia;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Phần mở rộng của đánh giá lưu ở MongoDB (collection danh_gia_mo_rong): tag, ẩn danh, ảnh/video.
 * Liên kết với MariaDB qua danhGiaId = danh_gia.id. Chỉ ghi SAU KHI MariaDB commit.
 * Đây là DOCUMENT Mongo - không lẫn với entity JPA.
 */
@Document(collection = "danh_gia_mo_rong")
@Getter
@Setter
@NoArgsConstructor
public class DanhGiaMoRong {

    @Id
    private String id;

    @Indexed(unique = true)
    private Long danhGiaId;

    private List<String> tags = new ArrayList<>();

    /** Hiện tên dạng N***n trên trang sản phẩm. */
    private boolean anDanh;

    private List<TepDinhKem> media = new ArrayList<>();

    private Instant ngayTao;

    /** 1 ảnh / video đính kèm đánh giá. url = đường dẫn public /uploads/... */
    @Getter
    @Setter
    @NoArgsConstructor
    public static class TepDinhKem {
        private String url;
        /** ANH | VIDEO */
        private String loai;
        private String tenGoc;
        private long kichThuoc;

        public boolean laVideo() {
            return "VIDEO".equals(loai);
        }
    }
}
