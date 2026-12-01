package fit.iuh.smartphone.service.khachhang.danhgia;

import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DanhGiaServiceTest {
    @Test void tagGoiYPhanBietDienThoaiVaPhuKien() {
        var dienThoai = new ChiTietDonHang();
        var pbDienThoai = new PhienBanSanPham();
        pbDienThoai.setRam("8GB");
        dienThoai.setPhienBan(pbDienThoai);
        var phuKien = new ChiTietDonHang();
        var pbPhuKien = new PhienBanSanPham();
        pbPhuKien.setRam(null);
        phuKien.setPhienBan(pbPhuKien);
        assertTrue(DanhGiaService.tagGoiY(dienThoai).contains("Pin tốt"));
        assertTrue(DanhGiaService.tagGoiY(phuKien).contains("Sạc mát máy"));
    }
}
