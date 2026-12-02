package fit.iuh.smartphone.dto.khachhang.sanpham;

import org.springframework.data.domain.Page;

import java.util.List;

/** Kết quả tìm kiếm/lọc: trang sản phẩm + các lựa chọn cho sidebar (tính trên toàn bộ sản phẩm đang bán). */
public record KetQuaLoc(
        Page<SanPhamCardView> trang,
        List<MucDem> hang,
        List<MucDem> phanLoai,
        List<String> rams,
        List<String> roms,
        String tenDanhMuc
) {
}