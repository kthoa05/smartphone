package fit.iuh.smartphone.controller.khachhang.doitra;

import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.service.khachhang.doitra.DoiTraService;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.ui.ExtendedModelMap;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoiTraControllerTest {
    @Mock DoiTraService doiTraService;
    @Mock HoSoService hoSoService;
    @Mock DoiTraProperties props;
    @Mock TaiKhoanPrincipal user;
    @InjectMocks DoiTraController controller;

    @Test void danhSachYeuCauDoiTra() {
        when(user.getId()).thenReturn(11L);
        var page = new PageImpl<YeuCauDoiTra>(List.of());
        when(doiTraService.danhSach(11L, 0)).thenReturn(page);
        when(doiTraService.anhTheoYeuCau(page.getContent())).thenReturn(java.util.Map.of());
        var model = new ExtendedModelMap();
        assertEquals("account/returns", controller.danhSach(user, 0, model));
        assertEquals(page, model.getAttribute("trangYeuCau"));
        verify(hoSoService).layHoSo(11L);
    }
}
