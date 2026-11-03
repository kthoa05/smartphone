package fit.iuh.smartphone.dto.khachhang.sanpham;

import java.math.BigDecimal;
import java.util.List;

/** Du lieu trang so sanh toi da 3 san pham. */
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

    /** idsKhiBo = danh sach id con lai khi go cot nay (dung cho link "Go"). */
    public record CotSoSanh(
            Long id, String ten, String thuongHieu, String phanLoai, String anh,
            BigDecimal giaMin, BigDecimal giaBanMin, boolean conHang, String idsKhiBo) {

        public boolean coGiamGia() {
            return giaBanMin != null && giaMin != null && giaBanMin.compareTo(giaMin) < 0;
        }
    }

    public record NhomSoSanh(String ten, String icon, List<DongSoSanh> dongs) {
    }

    /** giongNhau = moi cot cung gia tri (de an khi bat "chi hien diem khac biet"). */
    public record DongSoSanh(String nhan, List<String> giaTri, boolean giongNhau) {
    }

    /** Gia thap nhat + tinh trang kho cua 1 dung luong o 1 san pham (gia = null: khong co dung luong nay). */
    public record OGia(BigDecimal gia, boolean conHang) {
    }

    public record DongGiaDungLuong(String dungLuong, List<OGia> o) {
    }

    public record LuaChon(Long id, String ten) {
    }
}