package fit.iuh.smartphone.dto.khachhang.danhgia;

import fit.iuh.smartphone.entity.danhgia.DanhGia;
import fit.iuh.smartphone.entity.danhgia.DanhGiaMoRong;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import java.util.List;

/** 1 sản phẩm trong trang đánh giá / trang "đánh giá của bạn". daGui = null nếu chưa đánh giá. */
public record DongDanhGiaView(
        ChiTietDonHang chiTiet,
        String anh,
        List<String> tagGoiY,
        DanhGia daGui,
        DanhGiaMoRong moRong   // tag / ẩn danh / ảnh-video (Mongo), có thể null
) {
    public boolean daDanhGia() {
        return daGui != null;
    }
}
