package fit.iuh.smartphone.entity.sanpham;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.Map;

/**
 * Nội dung sản phẩm lưu ở MongoDB (collection san_pham_noi_dung):
 * mô tả, thông số kỹ thuật, hình ảnh. Liên kết với MariaDB qua sanPhamId = san_pham.id.
 * Đây là DOCUMENT Mongo - không lẫn với entity JPA.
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

    /** Ảnh đại diện (ảnh đầu tiên), null nếu không có. */
    public String anhDaiDien() {
        return (hinhAnh != null && !hinhAnh.isEmpty()) ? hinhAnh.get(0) : null;
    }
}
