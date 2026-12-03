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
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.PhuongThucThanhToan;
import fit.iuh.smartphone.entity.donhang.ThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiGiaoDich;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatHangServiceTest {
    @Mock KhachHangRepository khachHangRepository;
    @Mock DonHangRepository donHangRepository;
    @Mock PhienBanSanPhamRepository phienBanRepository;
    @Mock KhuyenMaiRepository khuyenMaiRepository;
    @Mock DiaChiGiaoHangRepository diaChiRepository;
    @Mock LichSuTrangThaiDonHangRepository lichSuRepository;
    @Mock ThanhToanRepository thanhToanRepository;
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

    // ===== Tự hủy đơn VNPay quá hạn 15 phút (đặc tả 2.3.2) =====

    @Test
    @DisplayName("Đơn VNPay quá hạn chưa trả -> DA_HUY, hoàn tồn, trả AT Pay, lần thanh toán đang chờ -> THAT_BAI")
    void tuHuyDonQuaHan() {
        var don = donVnPay(LocalDateTime.now().minusMinutes(1));
        var dangCho = new ThanhToan();
        dangCho.setTrangThai(TrangThaiGiaoDich.DANG_CHO);
        when(donHangRepository.khoaTheoId(1L)).thenReturn(Optional.of(don));
        when(thanhToanRepository.findByDonHangIdAndTrangThai(1L, TrangThaiGiaoDich.DANG_CHO)).thenReturn(List.of(dangCho));

        service.huyDonQuaHan(1L);

        assertEquals(TrangThaiDonHang.DA_HUY, don.getTrangThai());
        assertEquals(TrangThaiGiaoDich.THAT_BAI, dangCho.getTrangThai());
        verify(phienBanRepository).congTon(7L, 2);
        verify(atPayService).hoanTuHuyDon(any(), any());
        verify(lichSuRepository).save(any());
    }

    @Test
    @DisplayName("IPN vừa ghi nhận đã thanh toán trước khi job chạy -> không hủy")
    void khongHuyDonDaThanhToan() {
        var don = donVnPay(LocalDateTime.now().minusMinutes(1));
        don.setTrangThaiThanhToan(TrangThaiThanhToan.DA_THANH_TOAN);
        when(donHangRepository.khoaTheoId(1L)).thenReturn(Optional.of(don));

        service.huyDonQuaHan(1L);

        assertEquals(TrangThaiDonHang.CHO_XAC_NHAN, don.getTrangThai());
        verify(phienBanRepository, never()).congTon(any(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    @DisplayName("Đơn còn trong hạn -> không hủy")
    void khongHuyDonConHan() {
        var don = donVnPay(LocalDateTime.now().plusMinutes(5));
        when(donHangRepository.khoaTheoId(1L)).thenReturn(Optional.of(don));

        service.huyDonQuaHan(1L);

        assertEquals(TrangThaiDonHang.CHO_XAC_NHAN, don.getTrangThai());
    }

    // ===== Email xác nhận đơn: COD gửi ngay, VNPay chờ thanh toán thành công =====

    @Test
    @DisplayName("Đặt COD: ghi outbox ORDER_CREATED để gửi email xác nhận ngay")
    void datCodGhiOutboxXacNhan() {
        chuanBiDatHang();

        service.datHang(5L, formDat(PhuongThucThanhToan.COD), java.util.Map.of(7L, 1));

        verify(outboxRepository).save(any());
    }

    @Test
    @DisplayName("Đặt VNPay: chưa ghi outbox nào (email gửi khi VNPay báo thanh toán thành công)")
    void datVnPayChuaGuiEmail() {
        chuanBiDatHang();

        var don = service.datHang(5L, formDat(PhuongThucThanhToan.VNPAY), java.util.Map.of(7L, 1));

        assertEquals(PhuongThucThanhToan.VNPAY, don.getPhuongThucThanhToan());
        verify(outboxRepository, never()).save(any());
    }

    /** Khách hoạt động, giỏ 1 dòng 5.000đ còn hàng, địa chỉ trong sổ, trừ tồn thành công, không dùng AT Pay. */
    private void chuanBiDatHang() {
        var tk = new TaiKhoan();
        tk.setId(5L);
        var khach = new KhachHang();
        khach.setTaiKhoan(tk);
        khach.setTaiKhoanId(5L);
        when(khachHangRepository.findById(5L)).thenReturn(Optional.of(khach));
        var gia = BigDecimal.valueOf(5_000);
        when(gioHangService.taoDong(any())).thenReturn(List.of(
                new fit.iuh.smartphone.dto.khachhang.giohang.DongGioHang(7L, 1L, "Máy thử", "Đen", null, gia, gia, 1, 10, true)));
        var dc = new fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang();
        dc.setTenNguoiNhan("Khách");
        dc.setSoDienThoai("0900000000");
        dc.setDiaChiCuThe("1 Nguyễn Văn Bảo");
        dc.setPhuongXa("Phường 4");
        dc.setTinhThanh("TP.HCM");
        when(diaChiRepository.findByIdAndKhachHangId(3L, 5L)).thenReturn(Optional.of(dc));
        when(atPayService.tinhTienApDung(any(), any())).thenReturn(BigDecimal.ZERO);
        when(donHangRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(phienBanRepository.truTon(7L, 1)).thenReturn(1);
    }

    private static fit.iuh.smartphone.dto.khachhang.dathang.DatHangForm formDat(PhuongThucThanhToan pt) {
        var form = new fit.iuh.smartphone.dto.khachhang.dathang.DatHangForm();
        form.setDiaChiId(3L);
        form.setPhuongThucThanhToan(pt);
        return form;
    }

    private static DonHang donVnPay(LocalDateTime han) {
        var tk = new TaiKhoan();
        tk.setId(5L);
        var khach = new KhachHang();
        khach.setTaiKhoan(tk);
        khach.setTaiKhoanId(5L);
        var don = new DonHang();
        don.setId(1L);
        don.setMaDonHang("DH261201001");
        don.setKhachHang(khach);
        don.setPhuongThucThanhToan(PhuongThucThanhToan.VNPAY);
        don.setTongThanhToan(BigDecimal.valueOf(10_000_000));
        don.setHanThanhToan(han);
        var pb = new PhienBanSanPham();
        pb.setId(7L);
        var ct = new ChiTietDonHang();
        ct.setPhienBan(pb);
        ct.setSoLuong(2);
        don.themChiTiet(ct);
        return don;
    }
}
