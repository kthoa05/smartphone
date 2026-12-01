package fit.iuh.smartphone.service.khachhang.thanhtoan;

import fit.iuh.smartphone.config.hethong.VnPayProperties;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.PhuongThucThanhToan;
import fit.iuh.smartphone.entity.donhang.ThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiGiaoDich;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.donhang.ThanhToanRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Unit test thanh toan VNPay (dac ta 2.3.2): tao URL co chu ky, xu ly IPN/Return idempotent. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VnPayServiceTest {

    @Mock DonHangRepository donHangRepository;
    @Mock ThanhToanRepository thanhToanRepository;
    @Mock DatHangService datHangService;

    VnPayService service;
    DonHang don;
    ThanhToan lanThanhToan;

    @BeforeEach
    void setUp() {
        var props = new VnPayProperties();
        props.setMock(true);
        props.setTmnCode("TESTCODE");
        props.setHashSecret("khoa-bi-mat-test");
        service = new VnPayService(props, donHangRepository, thanhToanRepository, datHangService);

        don = new DonHang();
        don.setId(1L);
        don.setMaDonHang("DH261201001");
        don.setPhuongThucThanhToan(PhuongThucThanhToan.VNPAY);
        don.setTongThanhToan(BigDecimal.valueOf(10_000_000));
        don.setTienAtPay(BigDecimal.valueOf(2_000_000));
        don.setHanThanhToan(LocalDateTime.now().plusMinutes(15));

        lanThanhToan = new ThanhToan();
        lanThanhToan.setMaThamChieu("DH261201001T1");
        lanThanhToan.setSoTien(BigDecimal.valueOf(8_000_000));
        lanThanhToan.setTrangThai(TrangThaiGiaoDich.DANG_CHO);

        when(donHangRepository.findByMaDonHangAndKhachHangTaiKhoanId("DH261201001", 5L)).thenReturn(Optional.of(don));
        when(donHangRepository.khoaTheoId(1L)).thenReturn(Optional.of(don));
        when(thanhToanRepository.timDonHangId("DH261201001T1")).thenReturn(Optional.of(1L));
        when(thanhToanRepository.findByMaThamChieu("DH261201001T1")).thenReturn(Optional.of(lanThanhToan));
    }

    @Test
    @DisplayName("Tạo URL: thu phần còn lại sau AT Pay (x100), có chữ ký hợp lệ, lưu lần thanh toán T1")
    void taoUrlThanhToan() {
        var url = service.taoUrlThanhToan("DH261201001", 5L, "127.0.0.1", "http://localhost:8086/checkout/vnpay-return");

        assertTrue(url.startsWith("/checkout/vnpay-mock?"));
        var params = docQuery(url.substring(url.indexOf('?') + 1));
        assertEquals("800000000", params.get("vnp_Amount"));
        assertEquals("DH261201001T1", params.get("vnp_TxnRef"));
        assertEquals("TESTCODE", params.get("vnp_TmnCode"));
        assertTrue(service.chuKyHopLe(params), "Chu ky phai kiem tra lai duoc");

        var luu = ArgumentCaptor.forClass(ThanhToan.class);
        verify(thanhToanRepository).save(luu.capture());
        assertEquals(TrangThaiGiaoDich.DANG_CHO, luu.getValue().getTrangThai());
        assertEquals(0, BigDecimal.valueOf(8_000_000).compareTo(luu.getValue().getSoTien()));
    }

    @Test
    @DisplayName("Đơn quá hạn 15 phút -> không cho tạo lần thanh toán mới")
    void taoUrlKhiQuaHan() {
        don.setHanThanhToan(LocalDateTime.now().minusMinutes(1));

        assertThrows(NghiepVuException.class,
                () -> service.taoUrlThanhToan("DH261201001", 5L, "127.0.0.1", "http://x/return"));
        verify(thanhToanRepository, never()).save(any());
    }

    @Test
    @DisplayName("Sửa tham số sau khi ký -> 97 Invalid Checksum, không đụng DB")
    void saiChuKy() {
        var params = ketQuaTuCong(true);
        params.put("vnp_Amount", "100");

        var kq = service.xuLyKetQua(params);

        assertEquals("97", kq.rspCode());
        verifyNoInteractions(donHangRepository);
    }

    @Test
    @DisplayName("Thanh toán thành công -> đơn DA_THANH_TOAN; gọi lại lần 2 (IPN + Return) -> 02, không ghi 2 lần")
    void thanhCongVaIdempotent() {
        var params = ketQuaTuCong(true);

        var lan1 = service.xuLyKetQua(params);
        var lan2 = service.xuLyKetQua(params);

        assertEquals("00", lan1.rspCode());
        assertTrue(lan1.thanhCong());
        assertEquals(TrangThaiThanhToan.DA_THANH_TOAN, don.getTrangThaiThanhToan());
        assertEquals(TrangThaiGiaoDich.THANH_CONG, lanThanhToan.getTrangThai());
        assertEquals("02", lan2.rspCode());
        verify(datHangService, times(1)).ghiOutbox(eq(don), eq("PAYMENT_SUCCEEDED"), any());
    }

    @Test
    @DisplayName("Số tiền VNPay báo về khác số tiền đã lưu -> 04, không ghi nhận")
    void saiSoTien() {
        lanThanhToan.setSoTien(BigDecimal.valueOf(9_000_000));

        var kq = service.xuLyKetQua(ketQuaTuCong(true));

        assertEquals("04", kq.rspCode());
        assertEquals(TrangThaiThanhToan.CHUA_THANH_TOAN, don.getTrangThaiThanhToan());
        assertEquals(TrangThaiGiaoDich.DANG_CHO, lanThanhToan.getTrangThai());
    }

    @Test
    @DisplayName("Khách hủy ở cổng (mã 24) -> lần thanh toán THAT_BAI, đơn vẫn chờ thanh toán lại")
    void khachHuyGiaoDich() {
        var kq = service.xuLyKetQua(ketQuaTuCong(false));

        assertEquals("00", kq.rspCode());
        assertFalse(kq.thanhCong());
        assertEquals(TrangThaiGiaoDich.THAT_BAI, lanThanhToan.getTrangThai());
        assertEquals(TrangThaiThanhToan.CHUA_THANH_TOAN, don.getTrangThaiThanhToan());
    }

    @Test
    @DisplayName("Tiền về sau khi đơn đã tự hủy -> ghi outbox PAYMENT_NEEDS_REFUND, không đánh dấu đã thanh toán")
    void tienVeSauKhiHuy() {
        don.setTrangThai(TrangThaiDonHang.DA_HUY);

        var kq = service.xuLyKetQua(ketQuaTuCong(true));

        assertFalse(kq.thanhCong());
        assertEquals(TrangThaiThanhToan.CHUA_THANH_TOAN, don.getTrangThaiThanhToan());
        verify(datHangService).ghiOutbox(eq(don), eq("PAYMENT_NEEDS_REFUND"), any());
    }

    @Test
    @DisplayName("Mã tham chiếu không tồn tại -> 01")
    void khongTimThayGiaoDich() {
        var yeuCau = new HashMap<String, String>();
        yeuCau.put("vnp_Amount", "800000000");
        yeuCau.put("vnp_TxnRef", "DH000000000T1");
        yeuCau.put("vnp_OrderInfo", "x");
        var params = docQuery(service.taoKetQuaGiaLap(yeuCau, true));

        assertEquals("01", service.xuLyKetQua(params).rspCode());
    }

    /** Ket qua giong VNPay tra ve cho lan DH261201001T1 (8.000.000d), ky bang cung khoa. */
    private Map<String, String> ketQuaTuCong(boolean thanhCong) {
        var yeuCau = new HashMap<String, String>();
        yeuCau.put("vnp_Amount", "800000000");
        yeuCau.put("vnp_TxnRef", "DH261201001T1");
        yeuCau.put("vnp_OrderInfo", "Thanh toan don hang DH261201001");
        return docQuery(service.taoKetQuaGiaLap(yeuCau, thanhCong));
    }

    private static Map<String, String> docQuery(String query) {
        var map = new HashMap<String, String>();
        for (var cap : query.split("&")) {
            var i = cap.indexOf('=');
            map.put(cap.substring(0, i), URLDecoder.decode(cap.substring(i + 1), StandardCharsets.US_ASCII));
        }
        return map;
    }
}
