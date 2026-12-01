package fit.iuh.smartphone.service.khachhang.dathang;

import fit.iuh.smartphone.dto.khachhang.giohang.DongGioHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.khuyenmai.KhuyenMai;
import fit.iuh.smartphone.entity.khuyenmai.LoaiGiam;
import fit.iuh.smartphone.entity.khuyenmai.TrangThaiKhuyenMai;
import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.khuyenmai.KhuyenMaiRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test cho {@link KhuyenMaiService#apMa}: kiem tra dieu kien ap voucher (dac ta 2.3.2).
 * Mock 2 repository -> khong can DB. Moi rule nghiep vu co 1 test loi rieng.
 */
@ExtendWith(MockitoExtension.class)
class KhuyenMaiServiceTest {

    private static final Long KHACH_ID = 10L;
    private static final Long KM_ID = 99L;

    @Mock KhuyenMaiRepository khuyenMaiRepository;
    @Mock DonHangRepository donHangRepository;
    @InjectMocks KhuyenMaiService service;

    private KhuyenMai km;
    private KhachHang khach;
    private List<DongGioHang> gio;
    private BigDecimal tamTinh;

    @BeforeEach
    void setUp() {
        // Voucher hop le mac dinh: giam 500.000d, don toi thieu 5 trieu, con luot, ap dung moi san pham
        km = new KhuyenMai();
        km.setId(KM_ID);
        km.setMaKhuyenMai("GIAM500K");
        km.setTenKhuyenMai("Giảm 500K");
        km.setLoaiGiam(LoaiGiam.SO_TIEN);
        km.setGiaTriGiam(new BigDecimal("500000"));
        km.setDonToiThieu(new BigDecimal("5000000"));
        km.setSoLuotToiDa(100);
        km.setSoLuotDaDung(0);
        km.setSoLuotMoiKhach(1);
        km.setTrangThai(TrangThaiKhuyenMai.DANG_CHAY);
        km.setNgayBatDau(LocalDateTime.now().minusDays(1));
        km.setNgayKetThuc(LocalDateTime.now().plusDays(7));

        khach = new KhachHang();
        khach.setTaiKhoanId(KHACH_ID);
        khach.setHang(hang(1, "Đồng"));

        // Gio: 2 x 6.000.000 (SP 1) + 1 x 3.000.000 (SP 2) = 15.000.000
        gio = List.of(dong(101L, 1L, "6000000", 2), dong(201L, 2L, "3000000", 1));
        tamTinh = new BigDecimal("15000000");
    }

    /** Voucher tim thay theo ma. */
    private void coVoucher() {
        when(khuyenMaiRepository.findByMaKhuyenMaiIgnoreCase("GIAM500K")).thenReturn(Optional.of(km));
    }

    /** Khach chua dung voucher nay lan nao. */
    private void khachChuaDungMa() {
        when(donHangRepository.countByKhachHangTaiKhoanIdAndKhuyenMaiIdAndTrangThaiNot(
                KHACH_ID, KM_ID, TrangThaiDonHang.DA_HUY)).thenReturn(0L);
    }

    // ===================== TRUONG HOP THANH CONG =====================

    @Nested
    @DisplayName("Áp mã thành công")
    class ThanhCong {

        @Test
        @DisplayName("Giảm số tiền cố định, mã có khoảng trắng & chữ thường vẫn nhận")
        void giamSoTienCoDinh() {
            when(khuyenMaiRepository.findByMaKhuyenMaiIgnoreCase("giam500k")).thenReturn(Optional.of(km));
            khachChuaDungMa();

            var kq = service.apMa("  giam500k  ", khach, gio, tamTinh);

            assertEquals(new BigDecimal("500000"), kq.tienGiam());
            assertEquals(km, kq.khuyenMai());
        }

        @Test
        @DisplayName("Giảm % bị chặn bởi mức giảm tối đa")
        void giamPhanTramBiChanToiDa() {
            km.setLoaiGiam(LoaiGiam.PHAN_TRAM);
            km.setGiaTriGiam(new BigDecimal("10"));        // 10% cua 15tr = 1.5tr
            km.setGiamToiDa(new BigDecimal("1000000"));    // nhung chi giam toi da 1tr
            coVoucher();
            khachChuaDungMa();

            var kq = service.apMa("GIAM500K", khach, gio, tamTinh);

            assertEquals(new BigDecimal("1000000"), kq.tienGiam());
        }

        @Test
        @DisplayName("Tiền giảm được phân bổ xuống từng dòng, tổng phân bổ = tiền giảm")
        void phanBoTheoTyLe() {
            coVoucher();
            khachChuaDungMa();

            var kq = service.apMa("GIAM500K", khach, gio, tamTinh);

            // 12tr/15tr * 500k = 400k ; dong cuoi nhan phan con lai 100k
            assertEquals(new BigDecimal("400000"), kq.phanBo().get(101L));
            assertEquals(new BigDecimal("100000"), kq.phanBo().get(201L));
            var tong = kq.phanBo().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            assertEquals(kq.tienGiam(), tong);
        }

        @Test
        @DisplayName("Mã chỉ áp cho 1 sản phẩm -> chỉ tính trên dòng của sản phẩm đó")
        void chiApDungChoSanPhamTrongDanhSach() {
            km.setLoaiGiam(LoaiGiam.PHAN_TRAM);
            km.setGiaTriGiam(new BigDecimal("10"));
            km.setSanPhamIds(Set.of(2L));                  // chi SP 2 (3tr) -> giam 300k
            coVoucher();
            khachChuaDungMa();

            var kq = service.apMa("GIAM500K", khach, gio, tamTinh);

            assertEquals(new BigDecimal("300000"), kq.tienGiam());
            assertEquals(1, kq.phanBo().size());
            assertTrue(kq.phanBo().containsKey(201L));
        }
    }

    // ===================== TRUONG HOP LOI =====================

    @Nested
    @DisplayName("Áp mã thất bại")
    class ThatBai {

        @Test
        @DisplayName("Mã không tồn tại")
        void maKhongTonTai() {
            when(khuyenMaiRepository.findByMaKhuyenMaiIgnoreCase("KHONGCO")).thenReturn(Optional.empty());

            var ex = assertThrows(NghiepVuException.class,
                    () -> service.apMa("KHONGCO", khach, gio, tamTinh));

            assertEquals("Mã giảm giá không tồn tại", ex.getMessage());
            verify(donHangRepository, never()).countByKhachHangTaiKhoanIdAndKhuyenMaiIdAndTrangThaiNot(
                    anyLong(), anyLong(), any());
        }

        @Test
        @DisplayName("Mã đã hết hạn")
        void maHetHan() {
            km.setNgayKetThuc(LocalDateTime.now().minusHours(1));
            coVoucher();

            var ex = assertThrows(NghiepVuException.class,
                    () -> service.apMa("GIAM500K", khach, gio, tamTinh));

            assertTrue(ex.getMessage().contains("hết hiệu lực"));
        }

        @Test
        @DisplayName("Mã bị tạm dừng (không ở trạng thái DANG_CHAY)")
        void maKhongDangChay() {
            km.setTrangThai(TrangThaiKhuyenMai.TAM_NGUNG);
            coVoucher();

            assertThrows(NghiepVuException.class, () -> service.apMa("GIAM500K", khach, gio, tamTinh));
        }

        @Test
        @DisplayName("Mã đã hết lượt sử dụng")
        void maHetLuot() {
            km.setSoLuotDaDung(100);
            coVoucher();

            var ex = assertThrows(NghiepVuException.class,
                    () -> service.apMa("GIAM500K", khach, gio, tamTinh));

            assertTrue(ex.getMessage().contains("hết lượt"));
        }

        @Test
        @DisplayName("Đơn chưa đạt giá trị tối thiểu")
        void donChuaDuToiThieu() {
            coVoucher();

            var ex = assertThrows(NghiepVuException.class,
                    () -> service.apMa("GIAM500K", khach, gio, new BigDecimal("4999999")));

            assertTrue(ex.getMessage().contains("tối thiểu"));
        }

        @Test
        @DisplayName("Hạng thành viên chưa đủ")
        void hangChuaDu() {
            km.setHangToiThieu(hang(3, "Vàng"));          // khach dang hang Dong (thu tu 1)
            coVoucher();

            var ex = assertThrows(NghiepVuException.class,
                    () -> service.apMa("GIAM500K", khach, gio, tamTinh));

            assertTrue(ex.getMessage().contains("Vàng"));
        }

        @Test
        @DisplayName("Mã sinh viên nhưng khách chưa xác minh sinh viên")
        void chiChoSinhVien() {
            km.setChiChoSinhVien(true);
            khach.setLaSinhVien(false);
            coVoucher();

            var ex = assertThrows(NghiepVuException.class,
                    () -> service.apMa("GIAM500K", khach, gio, tamTinh));

            assertTrue(ex.getMessage().contains("sinh viên"));
        }

        @Test
        @DisplayName("Mã đơn đầu tiên nhưng khách đã có đơn")
        void chiDonDauTien() {
            km.setChiDonDauTien(true);
            coVoucher();
            when(donHangRepository.countByKhachHangTaiKhoanIdAndTrangThaiNot(KHACH_ID, TrangThaiDonHang.DA_HUY))
                    .thenReturn(2L);

            var ex = assertThrows(NghiepVuException.class,
                    () -> service.apMa("GIAM500K", khach, gio, tamTinh));

            assertTrue(ex.getMessage().contains("đơn hàng đầu tiên"));
        }

        @Test
        @DisplayName("Khách đã dùng hết số lượt cho phép của mã")
        void khachDaDungHetLuot() {
            coVoucher();
            when(donHangRepository.countByKhachHangTaiKhoanIdAndKhuyenMaiIdAndTrangThaiNot(
                    eq(KHACH_ID), eq(KM_ID), eq(TrangThaiDonHang.DA_HUY))).thenReturn(1L);

            var ex = assertThrows(NghiepVuException.class,
                    () -> service.apMa("GIAM500K", khach, gio, tamTinh));

            assertTrue(ex.getMessage().startsWith("Bạn đã dùng hết lượt"));
        }

        @Test
        @DisplayName("Mã không áp dụng cho sản phẩm nào trong giỏ")
        void khongApDungChoSanPhamTrongGio() {
            km.setSanPhamIds(Set.of(777L));
            coVoucher();
            khachChuaDungMa();

            var ex = assertThrows(NghiepVuException.class,
                    () -> service.apMa("GIAM500K", khach, gio, tamTinh));

            assertTrue(ex.getMessage().contains("không áp dụng"));
        }
    }

    // ===================== HELPERS =====================

    private static HangThanhVien hang(int thuTu, String ten) {
        var h = new HangThanhVien();
        h.setThuTu(thuTu);
        h.setTenHang(ten);
        return h;
    }

    private static DongGioHang dong(Long phienBanId, Long sanPhamId, String donGia, int soLuong) {
        var gia = new BigDecimal(donGia);
        return new DongGioHang(phienBanId, sanPhamId, "SP " + sanPhamId, "Đen / 8GB / 256GB", null,
                gia, gia, soLuong, 50, true);
    }
}
