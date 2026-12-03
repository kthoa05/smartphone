package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.dto.khachhang.taikhoan.HoSoView;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.repository.taikhoan.HangThanhVienRepository;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.dathang.KhuyenMaiService;
import fit.iuh.smartphone.service.khachhang.hangthanhvien.HangThanhVienService;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UuDaiControllerTest {
    @Mock HoSoService hoSoService;
    @Mock KhuyenMaiService khuyenMaiService;
    @Mock HangThanhVienRepository hangRepository;
    @Mock HangThanhVienService hangThanhVienService;
    @Mock TaiKhoanPrincipal user;
    @InjectMocks UuDaiController controller;

    @Test void hienThiTrangUuDai() {
        when(user.getId()).thenReturn(5L);
        HoSoView hoSo = mock(HoSoView.class);
        when(hoSo.khach()).thenReturn(mock(KhachHang.class));
        when(hoSoService.layHoSo(5L)).thenReturn(hoSo);
        when(khuyenMaiService.voucherCuaTaiKhoan(any())).thenReturn(List.of());
        when(hangRepository.findAllByOrderByThuTuAsc()).thenReturn(List.of());
        var model = new ExtendedModelMap();
        assertEquals("account/benefits", controller.trangUuDai(user, model));
        assertEquals(false, model.getAttribute("eduConDung"));
        assertEquals(List.of(), model.getAttribute("vouchers"));
    }
}
