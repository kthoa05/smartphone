package fit.iuh.smartphone.dto.khachhang.danhgia;

import fit.iuh.smartphone.entity.danhgia.DanhGia;
import fit.iuh.smartphone.entity.danhgia.DanhGiaMoRong;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import java.util.List;

/** 1 san pham trong trang danh gia / trang "danh gia cua ban". daGui = null neu chua danh gia. */
public record DongDanhGiaView(
        ChiTietDonHang chiTiet,
        String anh,
        List<String> tagGoiY,
        DanhGia daGui,
        DanhGiaMoRong moRong   // tag / an danh / anh-video (Mongo), co the null
) {
    public boolean daDanhGia() {
        return daGui != null;
    }
}
