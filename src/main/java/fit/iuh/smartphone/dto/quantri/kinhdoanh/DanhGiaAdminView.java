package fit.iuh.smartphone.dto.quantri.kinhdoanh;

import fit.iuh.smartphone.entity.danhgia.DanhGia;

import java.time.LocalDateTime;

/** 1 dong trong trang quan ly danh gia (dac ta 2.4.6). tenSanPham = null neu san pham da bi xoa. */
public record DanhGiaAdminView(Long id, Long sanPhamId, String tenSanPham, Long khachHangId, int soSao,
                               String binhLuan, LocalDateTime ngayTao, boolean hienThi, String lyDoAn) {

    public static DanhGiaAdminView tu(DanhGia d, String tenSanPham) {
        return new DanhGiaAdminView(d.getId(), d.getSanPhamId(), tenSanPham, d.getKhachHangId(), d.getSoSao(),
                d.getBinhLuan(), d.getNgayTao(), d.isHienThi(), d.getLyDoAn());
    }
}
