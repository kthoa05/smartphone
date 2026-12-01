package fit.iuh.smartphone.service.khachhang.doitra;

import fit.iuh.smartphone.entity.doitra.LoaiYeuCau;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class DoiTraServiceTest {
    @Test void lyDoDoiVaTraDuocKhaiBaoRieng() {
        assertTrue(DoiTraService.lyDo(LoaiYeuCau.DOI).contains("Muốn đổi sang màu / dung lượng khác"));
        assertTrue(DoiTraService.lyDo(LoaiYeuCau.TRA).contains("Không còn nhu cầu sử dụng"));
    }

    @Test void tinhTienThucTraTheoSoLuongYeuCau() {
        var ct = new ChiTietDonHang();
        ct.setThanhTien(new BigDecimal("3000000"));
        ct.setSoLuong(3);
        assertEquals(new BigDecimal("2000000"), DoiTraService.tienThucTra(ct, 2));
    }
}
