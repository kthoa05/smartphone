package fit.iuh.smartphone.dto.khachhang.giohang;

import fit.iuh.smartphone.dto.khachhang.dathang.VoucherView;
import java.math.BigDecimal;
import java.util.List;

/** Toan bo du lieu man hinh gio hang. */
public record CartView(
        List<CartLine> dong,
        int tongSoLuong,
        BigDecimal tamTinh,            // tong gia niem yet
        BigDecimal giamGiaSanPham,     // niem yet - gia ban
        BigDecimal sauGiamSanPham,     // tong gia ban
        String maVoucher,              // null neu chua ap voucher
        String tenVoucher,
        BigDecimal giamVoucher,
        BigDecimal phiVanChuyen,
        BigDecimal tongCong,
        BigDecimal conThieuMienPhiShip, // can mua them bao nhieu de mien phi ship (0 = da du)
        List<VoucherView> voucherGoiY,
        String canhBao                 // vd: voucher da ap khong con hop le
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

    /** Duoc sang buoc dat hang khi co hang va moi dong deu du ton kho. */
    public boolean datHangDuoc() {
        return !dong.isEmpty() && dong.stream().noneMatch(CartLine::khongDuTon);
    }
}