package fit.iuh.smartphone.dto.khachhang.sanpham;

import java.math.BigDecimal;
import java.util.List;

/**
 * Dữ liệu trang chi tiết sản phẩm (gộp MariaDB: sản phẩm + phiên bản + đánh giá, MongoDB: mô tả,
 * hình ảnh, thông số). Record chỉ dùng cho view Thymeleaf; gọi bằng cú pháp sp.ten().
 */
public record SanPhamChiTietView(
        Long id,
        String maSanPham,
        String tenSanPham,
        String thuongHieu,
        String phanLoai,            // "Flagship" / "Tầm trung" / "Phổ thông" / "Phụ kiện"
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
        String maEdu,               // mã voucher Edu đang chạy (null nếu không có)
        List<CotSoSanhNhanh> soSanhNhanh,
        String idsSoSanh            // "id,id,id" dùng cho link /products/compare
) {

    /** Một phiên bản (màu/RAM/dung lượng). giaEdu = giá dự kiến sau voucher Edu (null nếu không áp dụng). */
    public record PhienBanView(
            Long id, String sku, String mauSac, String ram, String dungLuong,
            BigDecimal gia, BigDecimal giaBan, BigDecimal giaEdu, int ton) {
    }

    public record NhomThongSo(String ten, String icon, List<DongThongSo> dongs) {
    }

    public record DongThongSo(String nhan, String giaTri) {
    }

    /** Phân bố sao (5 -> 1) kèm phần trăm để vẽ thanh. */
    public record SaoThanh(int sao, int soLuong, int phanTram) {
    }

    public record TomTatDanhGia(long tong, List<SaoThanh> thanhSao) {
    }

    public record DanhGiaView(String ten, String chuCai, int soSao, String binhLuan, String ngay, String phienBan) {
    }

    /** 1 cột trong khối "So sánh cấu hình" nhanh ở trang chi tiết. */
    public record CotSoSanhNhanh(
            Long id, String ten, String thuongHieu, String anh, BigDecimal giaBanMin,
            String chip, String manHinh, String cameraChinh, String pin, boolean hienTai) {
    }
}