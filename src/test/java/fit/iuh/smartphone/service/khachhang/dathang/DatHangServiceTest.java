package fit.iuh.smartphone.service.khachhang.dathang;

import com.fasterxml.jackson.databind.ObjectMapper;
import fit.iuh.smartphone.repository.donhang.*;
import fit.iuh.smartphone.repository.hethong.OutboxEventRepository;
import fit.iuh.smartphone.repository.khuyenmai.KhuyenMaiRepository;
import fit.iuh.smartphone.repository.sanpham.*;
import fit.iuh.smartphone.repository.taikhoan.*;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.atpay.AtPayService;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatHangServiceTest {
    @Mock KhachHangRepository khachHangRepository;
    @Mock DonHangRepository donHangRepository;
    @Mock PhienBanSanPhamRepository phienBanRepository;
    @Mock KhuyenMaiRepository khuyenMaiRepository;
    @Mock DiaChiGiaoHangRepository diaChiRepository;
    @Mock LichSuTrangThaiDonHangRepository lichSuRepository;
    @Mock
    OutboxEventRepository outboxRepository;
    @Mock SanPhamNoiDungRepository noiDungRepository;
    @Mock GioHangService gioHangService;
    @Mock KhuyenMaiService khuyenMaiService;
    @Mock AtPayService atPayService;
    @Mock ObjectMapper objectMapper;
    @InjectMocks DatHangService service;

    @Test void khongDatHangDuocNeuKhongTimThayKhach() {
        when(khachHangRepository.findById(100L)).thenReturn(java.util.Optional.empty());
        assertThrows(NghiepVuException.class, () -> service.layKhach(100L));
    }
}
