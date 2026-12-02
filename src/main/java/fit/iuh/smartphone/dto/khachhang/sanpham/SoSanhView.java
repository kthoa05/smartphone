package fit.iuh.smartphone.dto.khachhang.sanpham;

import java.math.BigDecimal;
import java.util.List;

/** Dữ liệu trang so sánh tối đa 3 sản phẩm. */
public record SoSanhView(
        List<CotSoSanh> cots,
        List<NhomSoSanh> nhoms,
        List<DongGiaDungLuong> bangGia,
        List<LuaChon> luaChon,
        String idsCsv
) {

    public boolean rong() {
        return cots.isEmpty();
    }

    public boolean duToiDa() {
        return cots.size() >= 3;
    }

    /** idsKhiBo = danh sách id còn lại khi gỡ cột này (dùng cho link "Gỡ"). */
    public record CotSoSanh(
            Long id, String ten, String thuongHieu, String phanLoai, String anh,
            BigDecimal giaMin, BigDecimal giaBanMin, boolean conHang, String idsKhiBo) {

        public boolean coGiamGia() {
            return giaBanMin != null && giaMin != null && giaBanMin.compareTo(giaMin) < 0;
        }
    }

    public record NhomSoSanh(String ten, String icon, List<DongSoSanh> dongs) {
    }

    /** giongNhau = mọi cột cùng giá trị (để ẩn khi bật "chỉ hiện điểm khác biệt"). */
    public record DongSoSanh(String nhan, List<String> giaTri, boolean giongNhau) {
    }

    /** Giá thấp nhất + tình trạng kho của 1 dung lượng ở 1 sản phẩm (gia = null: không có dung lượng này). */
    public record OGia(BigDecimal gia, boolean conHang) {
    }

    public record DongGiaDungLuong(String dungLuong, List<OGia> o) {
    }

    public record LuaChon(Long id, String ten) {
    }
}