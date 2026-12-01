package fit.iuh.smartphone.service.khachhang.donhang;

import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LichSuDonHangServiceTest {
    @Test void chiChoHuyDonChoXacNhanHoacDaXacNhan() {
        var don = new DonHang();
        don.setTrangThai(TrangThaiDonHang.CHO_XAC_NHAN);
        assertTrue(LichSuDonHangService.choPhepHuy(don));
        don.setTrangThai(TrangThaiDonHang.DA_XAC_NHAN);
        assertTrue(LichSuDonHangService.choPhepHuy(don));
        don.setTrangThai(TrangThaiDonHang.DANG_VAN_CHUYEN);
        assertFalse(LichSuDonHangService.choPhepHuy(don));
        don.setTrangThai(TrangThaiDonHang.DA_GIAO);
        assertFalse(LichSuDonHangService.choPhepHuy(don));
    }
}
