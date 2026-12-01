package fit.iuh.smartphone.service.khachhang.troly;

import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.service.khachhang.sanpham.CatalogService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class SanPhamToolsTest {
    @Test void coTheKhoiTaoToolVoiCacPhuThuoc() {
        var tools = new SanPhamTools(mock(CatalogService.class), mock(PhienBanSanPhamRepository.class),
                mock(SanPhamNoiDungRepository.class));
        assertNotNull(tools);
    }
}
