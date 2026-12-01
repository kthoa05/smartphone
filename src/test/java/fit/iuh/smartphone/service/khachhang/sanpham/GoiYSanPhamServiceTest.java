package fit.iuh.smartphone.service.khachhang.sanpham;

import fit.iuh.smartphone.config.ai.VectorJdbc;
import fit.iuh.smartphone.config.hethong.GoiYProperties;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class GoiYSanPhamServiceTest {
    @Mock VectorJdbc vectorJdbc;
    @Mock CatalogService catalogService;
    @Mock ChiTietDonHangRepository chiTietRepository;
    @Mock GoiYProperties props;
    @InjectMocks GoiYSanPhamService service;

    @Test void chuaCoSanPhamDaXemThiKhongGoiVectorDatabase() {
        assertTrue(service.coTheThich(java.util.List.of(), 5).isEmpty());
        verifyNoInteractions(vectorJdbc, catalogService);
    }
}
