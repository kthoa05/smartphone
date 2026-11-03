package fit.iuh.smartphone.dto.khachhang.sanpham;

import org.springframework.data.domain.Page;

import java.util.List;

/** Ket qua tim kiem/loc: trang san pham + cac lua chon cho sidebar (tinh tren toan bo san pham dang ban). */
public record KetQuaLoc(
        Page<SanPhamCardView> trang,
        List<MucDem> hang,
        List<MucDem> phanLoai,
        List<String> rams,
        List<String> roms,
        String tenDanhMuc
) {
}