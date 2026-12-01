package fit.iuh.smartphone.service.khachhang.hangthanhvien;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TinhHangThanhVienJobTest {
    @Mock HangThanhVienService hangThanhVienService;
    @InjectMocks TinhHangThanhVienJob job;

    @Test void chayTinhHangChoTatCaKhachHang() {
        when(hangThanhVienService.layTatCaKhachHangId()).thenReturn(List.of(1L, 2L, 3L));
        job.chay();
        verify(hangThanhVienService).tinhLaiHang(1L);
        verify(hangThanhVienService).tinhLaiHang(2L);
        verify(hangThanhVienService).tinhLaiHang(3L);
    }

    @Test void loiMotKhachKhongChanCacKhachConLai() {
        when(hangThanhVienService.layTatCaKhachHangId()).thenReturn(List.of(1L, 2L));
        doThrow(new IllegalStateException("test")).when(hangThanhVienService).tinhLaiHang(1L);
        job.chay();
        verify(hangThanhVienService).tinhLaiHang(2L);
    }
}
