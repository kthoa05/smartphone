package fit.iuh.smartphone.dto.khachhang.sanpham;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Kết quả tìm kiếm/lọc: trang sản phẩm + các lựa chọn cho bộ lọc (lấy trên toàn bộ sản phẩm đang bán):
 * tên hãng, các mức RAM / ROM, và tên danh mục đang lọc (để hiện trên chip).
 */
public record KetQuaLoc(
        Page<SanPhamCardView> trang,
        List<String> hang,
        List<String> rams,
        List<String> roms,
        String tenDanhMuc
) {
}
