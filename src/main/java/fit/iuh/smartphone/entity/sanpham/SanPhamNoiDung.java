package fit.iuh.smartphone.entity.sanpham;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.Map;

/**
 * Noi dung san pham luu o MongoDB (collection san_pham_noi_dung):
 * mo ta, thong so ky thuat, hinh anh. Lien ket voi MariaDB qua sanPhamId = san_pham.id.
 * Day la DOCUMENT Mongo - khong lan voi entity JPA.
 */
@Document(collection = "san_pham_noi_dung")
@Getter
@Setter
public class SanPhamNoiDung {

    @Id
    private String id;

    @Indexed(unique = true)
    private Long sanPhamId;

    private String maSanPham;

    private String moTa;

    private List<String> hinhAnh;

    private List<String> mauSac;

    private List<String> tags;
    private Map<String, Object> thongSoKyThuat;

    /** Anh dai dien (anh dau tien), null neu khong co. */
    public String anhDaiDien() {
        return (hinhAnh != null && !hinhAnh.isEmpty()) ? hinhAnh.get(0) : null;
    }
}
