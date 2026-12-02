package fit.iuh.smartphone.dto.khachhang.doitra;

import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Điều kiện đổi / trả của 1 đơn (đặc tả 2.3.5): đơn DA_GIAO và còn trong N ngày kể từ ngày nhận hàng (ngay_giao).
 * soNgayConLai làm tròn lên (còn 1 giờ cũng tính là "còn 1 ngày").
 */
public record DieuKienDoiTra(boolean daGiao, LocalDateTime hanCuoi, long soNgayConLai, boolean conHan) {

    public static DieuKienDoiTra tinh(DonHang don, int soNgay, LocalDateTime now) {
        if (don.getTrangThai() != TrangThaiDonHang.DA_GIAO || don.getNgayGiao() == null) {
            return new DieuKienDoiTra(false, null, 0, false);
        }
        var han = don.getNgayGiao().plusDays(soNgay);
        var conLai = Duration.between(now, han);
        var conHan = !conLai.isNegative() && !conLai.isZero();
        var soNgayCon = conHan ? (conLai.toHours() + 23) / 24 : 0;
        return new DieuKienDoiTra(true, han, soNgayCon, conHan);
    }

    public boolean quaHan() {
        return daGiao && !conHan;
    }
}
