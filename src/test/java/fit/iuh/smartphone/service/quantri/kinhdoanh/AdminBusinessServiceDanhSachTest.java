package fit.iuh.smartphone.service.quantri.kinhdoanh;

import fit.iuh.smartphone.entity.danhgia.DanhGia;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.repository.danhgia.DanhGiaRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Danh sách admin: lọc + phân trang ở CSDL, trả DTO (không lộ mật khẩu), không N+1. */
@ExtendWith(MockitoExtension.class)
class AdminBusinessServiceDanhSachTest {

    @Mock TaiKhoanRepository tkRepo;
    @Mock KhachHangRepository khRepo;
    @Mock DanhGiaRepository dgRepo;
    @Mock SanPhamRepository spRepo;
    @InjectMocks AdminBusinessService service;

    @Test
    @DisplayName("Tài khoản: từ khóa được cắt khoảng trắng, trang 20 dòng, gắn hạng từ hồ sơ khách; admin không có hạng")
    void danhSachTaiKhoan() {
        var khach = taiKhoan(10L, VaiTro.CUSTOMER);
        var admin = taiKhoan(1L, VaiTro.ADMIN);
        var hang = new HangThanhVien();
        hang.setId(2);
        hang.setTenHang("Bạc");
        var kh = new KhachHang();
        kh.setTaiKhoanId(10L);
        kh.setHang(hang);
        when(tkRepo.timChoAdmin(eq("linh"), eq(null), eq(null), eq(2), any())).thenReturn(new PageImpl<>(List.of(khach, admin)));
        when(khRepo.findAllById(List.of(10L, 1L))).thenReturn(List.of(kh));

        var page = service.danhSachTaiKhoan("  linh ", null, null, 2, 1);

        var trang = ArgumentCaptor.forClass(Pageable.class);
        verify(tkRepo).timChoAdmin(eq("linh"), eq(null), eq(null), eq(2), trang.capture());
        assertEquals(1, trang.getValue().getPageNumber());
        assertEquals(AdminBusinessService.SO_DONG_MOI_TRANG, trang.getValue().getPageSize());
        var dongKhach = page.getContent().get(0);
        assertTrue(dongKhach.laKhachHang());
        assertEquals("Bạc", dongKhach.tenHang());
        assertFalse(page.getContent().get(1).laKhachHang());
        assertNull(page.getContent().get(1).tenHang());
    }

    @Test
    @DisplayName("Đánh giá: gắn tên sản phẩm; sản phẩm đã xóa -> tên null")
    void danhSachDanhGia() {
        var d1 = new DanhGia();
        d1.setId(1L);
        d1.setSanPhamId(5L);
        var d2 = new DanhGia();
        d2.setId(2L);
        d2.setSanPhamId(9L);
        var sp = new SanPham();
        sp.setId(5L);
        sp.setTenSanPham("iPhone 16");
        when(dgRepo.timChoAdmin(eq(""), eq(false), eq(1), eq(null), any())).thenReturn(new PageImpl<>(List.of(d1, d2)));
        when(spRepo.findAllById(List.of(5L, 9L))).thenReturn(List.of(sp));

        var page = service.danhSachDanhGia(null, false, 1, null, -3);

        assertEquals("iPhone 16", page.getContent().get(0).tenSanPham());
        assertNull(page.getContent().get(1).tenSanPham());
    }

    @Test
    @DisplayName("Đặc tả 2.4.2: admin không được sửa họ tên / SĐT của khách hàng")
    void khongSuaThongTinKhach() {
        when(tkRepo.findById(10L)).thenReturn(java.util.Optional.of(taiKhoan(10L, VaiTro.CUSTOMER)));

        assertThrows(fit.iuh.smartphone.service.chung.NghiepVuException.class,
                () -> service.suaTaiKhoan(10L, "Ten Moi", "0911111111"));
    }

    private static TaiKhoan taiKhoan(Long id, VaiTro vaiTro) {
        var tk = new TaiKhoan();
        tk.setId(id);
        tk.setEmail("tk" + id + "@example.com");
        tk.setHoTen("TK " + id);
        tk.setMatKhauHash("hash-khong-duoc-lo");
        tk.setVaiTro(vaiTro);
        tk.setTrangThai(TrangThaiTaiKhoan.HOAT_DONG);
        return tk;
    }
}
