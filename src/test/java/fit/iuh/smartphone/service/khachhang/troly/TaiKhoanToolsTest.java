package fit.iuh.smartphone.service.khachhang.troly;

import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import fit.iuh.smartphone.service.khachhang.dathang.KhuyenMaiService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class TaiKhoanToolsTest {
    @Test void khongChoTraCuuThongTinNeuChuaDangNhap() {
        var tools = new TaiKhoanTools(mock(KhuyenMaiService.class), mock(DatHangService.class),
                mock(DonNhapService.class), mock(DonHangRepository.class));
        var result = tools.traCuuDon(null, new ToolContext(Map.of()));
        assertTrue(result.toString().contains("chưa đăng nhập"));
    }
}
