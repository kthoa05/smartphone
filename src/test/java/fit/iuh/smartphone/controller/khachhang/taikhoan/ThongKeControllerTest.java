package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import fit.iuh.smartphone.service.khachhang.taikhoan.ThongKeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ThongKeControllerTest {
    @Mock ThongKeService thongKeService;
    @Mock HoSoService hoSoService;
    @Mock TaiKhoanPrincipal user;
    @InjectMocks ThongKeController controller;

    @Test void ngayLocHopLe() {
        when(user.getId()).thenReturn(10L);
        var model = new ExtendedModelMap();
        assertEquals("account/statistics", controller.thongKe(user, "2026-01-01", "2026-06-30", model));
        verify(thongKeService).thongKe(eq(10L), any(), any());
        assertNull(model.getAttribute("error"));
    }

    @Test void ngayBatDauSauNgayKetThuc() {
        when(user.getId()).thenReturn(10L);
        var model = new ExtendedModelMap();
        controller.thongKe(user, "2026-06-30", "2026-01-01", model);
        assertEquals("Ngày bắt đầu phải trước ngày kết thúc", model.getAttribute("error"));
        verify(thongKeService).thongKe(eq(10L), any(), any());
    }

    @Test void ngayKhongDungDinhDang() {
        when(user.getId()).thenReturn(10L);
        var model = new ExtendedModelMap();
        controller.thongKe(user, "31-12-2026", "2026-12-31", model);
        assertEquals("Ngày lọc không hợp lệ", model.getAttribute("error"));
    }
}
