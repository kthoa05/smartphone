package fit.iuh.smartphone.dto.khachhang.giohang;

import fit.iuh.smartphone.dto.khachhang.dathang.VoucherView;
import java.math.BigDecimal;
import java.util.List;

/** Toàn bộ dữ liệu màn hình giỏ hàng. */
public record CartView(
        List<CartLine> dong,
        int tongSoLuong,
        BigDecimal tamTinh,            // tổng giá niêm yết
        BigDecimal giamGiaSanPham,     // niêm yết - giá bán
        BigDecimal sauGiamSanPham,     // tổng giá bán
        String maVoucher,              // null nếu chưa áp voucher
        String tenVoucher,
        BigDecimal giamVoucher,
        BigDecimal phiVanChuyen,
        BigDecimal tongCong,
        BigDecimal conThieuMienPhiShip, // cần mua thêm bao nhiêu để miễn phí ship (0 = đã đủ)
        List<VoucherView> voucherGoiY,
        String canhBao                 // vd: voucher đã áp không còn hợp lệ
) {
    public boolean trong() {
        return dong.isEmpty();
    }

    public boolean coVoucher() {
        return maVoucher != null;
    }

    public boolean coGiamSanPham() {
        return giamGiaSanPham.signum() > 0;
    }

    public boolean mienPhiShip() {
        return phiVanChuyen.signum() == 0;
    }

    public boolean coThieuMienPhiShip() {
        return conThieuMienPhiShip.signum() > 0;
    }

    public BigDecimal tietKiem() {
        return giamGiaSanPham.add(giamVoucher);
    }

    public boolean coTietKiem() {
        return tietKiem().signum() > 0;
    }

    /** Được sang bước đặt hàng khi có hàng và mọi dòng đều đủ tồn kho. */
    public boolean datHangDuoc() {
        return !dong.isEmpty() && dong.stream().noneMatch(CartLine::khongDuTon);
    }
}