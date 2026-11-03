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
 * Phan mo rong cua danh gia luu o MongoDB (collection danh_gia_mo_rong): tag, an danh, anh/video.
 * Lien ket voi MariaDB qua danhGiaId = danh_gia.id. Chi ghi SAU KHI MariaDB commit.
 * Day la DOCUMENT Mongo - khong lan voi entity JPA.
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

    /** Hien ten dang N***n tren trang san pham. */
    private boolean anDanh;

    private List<TepDinhKem> media = new ArrayList<>();

    private Instant ngayTao;

    /** 1 anh / video dinh kem danh gia. url = duong dan public /uploads/... */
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
