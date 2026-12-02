package fit.iuh.smartphone.service.quantri.donhang;

import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.PhuongThucThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/** Admin không được xác nhận đơn VNPay chưa thanh toán (đặc tả 2.3.2). */
@ExtendWith(MockitoExtension.class)
class AdminOrderServiceVnPayTest {

    @Mock DonHangRepository donHangRepository;
    @InjectMocks AdminOrderService service;

    @Test
    @DisplayName("Đơn VNPay chưa thanh toán -> admin không xác nhận được, đơn giữ nguyên")
    void khongXacNhanDonVnPayChuaTra() {
        var don = new DonHang();
        don.setId(1L);
        don.setMaDonHang("DH261201001");
        don.setPhuongThucThanhToan(PhuongThucThanhToan.VNPAY);
        when(donHangRepository.findByMaDonHang("DH261201001")).thenReturn(Optional.of(don));
        when(donHangRepository.khoaTheoId(1L)).thenReturn(Optional.of(don));

        assertThrows(NghiepVuException.class,
                () -> service.doiTrangThaiDon("DH261201001", TrangThaiDonHang.DA_XAC_NHAN, 1L, null));
        assertEquals(TrangThaiDonHang.CHO_XAC_NHAN, don.getTrangThai());
    }
}
