package fit.iuh.smartphone.service.khachhang.xacthuc;

import fit.iuh.smartphone.dto.khachhang.xacthuc.DangKyForm;
import fit.iuh.smartphone.entity.taikhoan.*;
import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.repository.taikhoan.HangThanhVienRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Dang ky tai khoan Guest -> Customer: trung email / SDT, ma hoa mat khau, tao khach hang + dia chi mac dinh. */
@ExtendWith(MockitoExtension.class)
class TaiKhoanServiceTest {

    @Mock TaiKhoanRepository taiKhoanRepository;
    @Mock KhachHangRepository khachHangRepository;
    @Mock HangThanhVienRepository hangThanhVienRepository;
    @Mock DiaChiGiaoHangRepository diaChiGiaoHangRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks TaiKhoanService service;

    private DangKyForm form;

    @BeforeEach
    void setUp() {
        form = new DangKyForm();
        form.setHoTen("  Nguyen Van A  ");
        form.setEmail("  a@example.com ");
        form.setSoDienThoai(" 0912345678 ");
        form.setMatKhau("123456");
        form.setNhapLaiMatKhau("123456");
        form.setDiaChiCuThe(" 12 Nguyen Van Bao ");
        form.setPhuongXa(" Phuong 4 ");
        form.setTinhThanh(" TP HCM ");
    }

    /** Chuan bi cac mock cho luong dang ky thanh cong (id tai khoan sinh ra = 7). */
    private HangThanhVien chuanBiThanhCong() {
        var hang = new HangThanhVien();
        hang.setId(1);
        hang.setMaHang("DONG");
        when(passwordEncoder.encode("123456")).thenReturn("HASH");
        when(taiKhoanRepository.save(any(TaiKhoan.class))).thenAnswer(inv -> {
            TaiKhoan t = inv.getArgument(0);
            t.setId(7L);
            return t;
        });
        when(hangThanhVienRepository.findFirstByOrderByThuTuAsc()).thenReturn(Optional.of(hang));
        return hang;
    }

    @Test
    void dangKyThanhCongTaoTaiKhoanCustomerDaKichHoat() {
        chuanBiThanhCong();
        when(khachHangRepository.count()).thenReturn(0L);

        var tk = service.dangKy(form);

        assertEquals(7L, tk.getId());
        assertEquals("a@example.com", tk.getEmail());
        assertEquals("0912345678", tk.getSoDienThoai());
        assertEquals("Nguyen Van A", tk.getHoTen());
        assertEquals(VaiTro.CUSTOMER, tk.getVaiTro());
        assertEquals(TrangThaiTaiKhoan.HOAT_DONG, tk.getTrangThai());
        assertTrue(tk.isDaKichHoat());
    }

    @Test
    void matKhauDuocMaHoaKhongLuuDangRoi() {
        chuanBiThanhCong();
        when(khachHangRepository.count()).thenReturn(0L);

        var tk = service.dangKy(form);

        assertEquals("HASH", tk.getMatKhauHash());
        assertNotEquals("123456", tk.getMatKhauHash());
        verify(passwordEncoder).encode("123456");
    }

    @Test
    void khachHangMoiNhanHangThanhVienThapNhatVaMaKH0001() {
        var hang = chuanBiThanhCong();
        when(khachHangRepository.count()).thenReturn(0L);

        service.dangKy(form);

        var captor = ArgumentCaptor.forClass(KhachHang.class);
        verify(khachHangRepository).save(captor.capture());
        assertEquals("KH0001", captor.getValue().getMaKhachHang());
        assertEquals(hang, captor.getValue().getHang());
        assertEquals(7L, captor.getValue().getTaiKhoan().getId());
    }

    @Test
    void maKhachHangBiTrungThiTangSoDenKhiKhongTrung() {
        chuanBiThanhCong();
        when(khachHangRepository.count()).thenReturn(4L);
        when(khachHangRepository.existsByMaKhachHang("KH0005")).thenReturn(true);
        when(khachHangRepository.existsByMaKhachHang("KH0006")).thenReturn(false);

        service.dangKy(form);

        var captor = ArgumentCaptor.forClass(KhachHang.class);
        verify(khachHangRepository).save(captor.capture());
        assertEquals("KH0006", captor.getValue().getMaKhachHang());
    }

    @Test
    void diaChiNhapLucDangKyThanhDiaChiGiaoHangMacDinh() {
        chuanBiThanhCong();
        when(khachHangRepository.count()).thenReturn(0L);

        service.dangKy(form);

        var captor = ArgumentCaptor.forClass(DiaChiGiaoHang.class);
        verify(diaChiGiaoHangRepository).save(captor.capture());
        var dc = captor.getValue();
        assertEquals(7L, dc.getKhachHangId());
        assertEquals("Nguyen Van A", dc.getTenNguoiNhan());
        assertEquals("0912345678", dc.getSoDienThoai());
        assertEquals("12 Nguyen Van Bao", dc.getDiaChiCuThe());
        assertEquals("Phuong 4", dc.getPhuongXa());
        assertEquals("TP HCM", dc.getTinhThanh());
        assertTrue(dc.isLaMacDinh());
    }

    @Test
    void emailDaTonTaiBiTuChoiVaKhongLuuGi() {
        form.setEmail("a@example.com");
        when(taiKhoanRepository.existsByEmail("a@example.com")).thenReturn(true);

        var ex = assertThrows(IllegalArgumentException.class, () -> service.dangKy(form));

        assertEquals("Email da duoc su dung", ex.getMessage());
        verify(taiKhoanRepository, never()).save(any());
        verify(khachHangRepository, never()).save(any());
        verify(diaChiGiaoHangRepository, never()).save(any());
    }

    @Test
    void soDienThoaiDaTonTaiBiTuChoiVaKhongLuuGi() {
        form.setEmail("a@example.com");
        form.setSoDienThoai("0912345678");
        when(taiKhoanRepository.existsByEmail("a@example.com")).thenReturn(false);
        when(taiKhoanRepository.existsBySoDienThoai("0912345678")).thenReturn(true);

        var ex = assertThrows(IllegalArgumentException.class, () -> service.dangKy(form));

        assertEquals("So dien thoai da duoc su dung", ex.getMessage());
        verify(taiKhoanRepository, never()).save(any());
    }

    @Test
    void chuaCauHinhHangThanhVienThiBaoLoiHeThong() {
        when(passwordEncoder.encode("123456")).thenReturn("HASH");
        when(taiKhoanRepository.save(any(TaiKhoan.class))).thenAnswer(inv -> inv.getArgument(0));
        when(hangThanhVienRepository.findFirstByOrderByThuTuAsc()).thenReturn(Optional.empty());

        var ex = assertThrows(IllegalStateException.class, () -> service.dangKy(form));

        assertEquals("Chua cau hinh hang thanh vien", ex.getMessage());
        verify(khachHangRepository, never()).save(any());
        verify(diaChiGiaoHangRepository, never()).save(any());
    }
}
