package fit.iuh.smartphone.dto;

import fit.iuh.smartphone.entity.ChiTietDonHang;
import fit.iuh.smartphone.entity.DanhGia;
import fit.iuh.smartphone.entity.DanhGiaMoRong;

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
