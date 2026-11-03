package fit.iuh.smartphone.dto.khachhang.sanpham;

import java.math.BigDecimal;
import java.util.List;

/**
 * Du lieu trang chi tiet san pham (gop MariaDB: san pham + phien ban + danh gia, MongoDB: mo ta,
 * hinh anh, thong so). Record view-only cho Thymeleaf; goi bang cu phap sp.ten().
 */
public record SanPhamChiTietView(
        Long id,
        String maSanPham,
        String tenSanPham,
        String thuongHieu,
        String phanLoai,            // "Flagship" / "Tam trung" / "Pho thong" / "Phu kien"
        String moTa,
        List<String> hinhAnh,
        List<PhienBanView> phienBans,
        Long phienBanMacDinhId,
        BigDecimal diemDanhGiaTb,
        int soDanhGia,
        List<NhomThongSo> thongSo,
        TomTatDanhGia tomTatDanhGia,
        List<DanhGiaView> danhGias,
        Integer saoLoc,
        boolean coTheDanhGia,
        String maEdu,               // ma voucher Edu dang chay (null neu khong co)
        List<CotSoSanhNhanh> soSanhNhanh,
        String idsSoSanh            // "id,id,id" dung cho link /products/compare
) {

    /** Mot phien ban (mau/RAM/dung luong). giaEdu = gia du kien sau voucher Edu (null neu khong ap dung). */
    public record PhienBanView(
            Long id, String sku, String mauSac, String ram, String dungLuong,
            BigDecimal gia, BigDecimal giaBan, BigDecimal giaEdu, int ton) {
    }

    public record NhomThongSo(String ten, String icon, List<DongThongSo> dongs) {
    }

    public record DongThongSo(String nhan, String giaTri) {
    }

    /** Phan bo sao (5 -> 1) kem phan tram de ve thanh. */
    public record SaoThanh(int sao, int soLuong, int phanTram) {
    }

    public record TomTatDanhGia(long tong, List<SaoThanh> thanhSao) {
    }

    public record DanhGiaView(String ten, String chuCai, int soSao, String binhLuan, String ngay, String phienBan) {
    }

    /** 1 cot trong khoi "So sanh cau hinh" nhanh o trang chi tiet. */
    public record CotSoSanhNhanh(
            Long id, String ten, String thuongHieu, String anh, BigDecimal giaBanMin,
            String chip, String manHinh, String cameraChinh, String pin, boolean hienTai) {
    }
}