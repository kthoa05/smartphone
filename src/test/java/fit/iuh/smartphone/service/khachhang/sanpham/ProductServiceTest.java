package fit.iuh.smartphone.service.khachhang.sanpham;

import fit.iuh.smartphone.repository.danhgia.DanhGiaRepository;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.repository.khuyenmai.KhuyenMaiRepository;
import fit.iuh.smartphone.repository.sanpham.*;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.springframework.data.domain.PageImpl;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock SanPhamRepository sanPhamRepository;
    @Mock PhienBanSanPhamRepository phienBanRepository;
    @Mock SanPhamNoiDungRepository noiDungRepository;
    @Mock DanhGiaRepository danhGiaRepository;
    @Mock ChiTietDonHangRepository chiTietDonHangRepository;
    @Mock KhachHangRepository khachHangRepository;
    @Mock KhuyenMaiRepository khuyenMaiRepository;
    @InjectMocks ProductService service;

    @Test void soSanhDanhSachRongKhongTruyVanSanPham() {
        when(sanPhamRepository.findByTrangThai(eq(TrangThaiSanPham.DANG_BAN), any())).thenReturn(new PageImpl<fit.iuh.smartphone.entity.sanpham.SanPham>(List.of()));
        var result = service.soSanh(List.of());
        assertNotNull(result);
        assertTrue(result.cots().isEmpty());
        verify(sanPhamRepository).findByTrangThai(eq(TrangThaiSanPham.DANG_BAN), any());
        verifyNoInteractions(phienBanRepository, noiDungRepository);
    }
}
