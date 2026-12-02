package fit.iuh.smartphone.service.khachhang.sanpham;

import fit.iuh.smartphone.dto.khachhang.sanpham.LocSanPhamForm;
import fit.iuh.smartphone.entity.sanpham.DanhMuc;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.sanpham.ThuongHieu;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceCustomerVisibilityTest {
    @Mock SanPhamRepository sanPhamRepo;
    @Mock PhienBanSanPhamRepository phienBanRepo;
    @Mock SanPhamNoiDungRepository noiDungRepo;
    @Mock DanhMucRepository danhMucRepo;
    @Mock ThuongHieuRepository thuongHieuRepo;
    @InjectMocks CatalogService catalog;

    @Test
    void chiHienSanPhamDaMoBanThuocDanhMucHienThiVaCoPhienBan() {
        var root = dm(1, "Điện thoại", true, null);
        var hidden = dm(2, "Danh mục ẩn", false, null);
        var hangDaCoHang = hang(1, "Apple");
        var hangMoi = hang(2, "Hãng mới");
        var visibleProduct = sanPham(101, root, hangDaCoHang);
        var hiddenProduct = sanPham(102, hidden, hangDaCoHang);
        var withoutVariant = sanPham(103, root, hangDaCoHang);
        var pb = new PhienBanSanPham();
        pb.setId(501L);
        pb.setSanPham(visibleProduct);
        pb.setDangBan(true);
        pb.setGia(new BigDecimal("12000000"));
        pb.setSoLuongTon(3);
        when(sanPhamRepo.findAllByTrangThai(TrangThaiSanPham.DANG_BAN))
                .thenReturn(List.of(visibleProduct, hiddenProduct, withoutVariant));
        when(phienBanRepo.findByDangBanTrueAndSanPhamTrangThai(TrangThaiSanPham.DANG_BAN))
                .thenReturn(List.of(pb));
        when(thuongHieuRepo.findAllByOrderByTenThuongHieuAsc())
                .thenReturn(List.of(hangDaCoHang, hangMoi));
        when(noiDungRepo.findBySanPhamIdIn(List.of(101L))).thenReturn(List.of());

        var loc = new LocSanPhamForm();
        loc.chuanHoa();
        var result = catalog.timKiem(loc, 12);
        assertEquals(1, result.trang().getTotalElements());
        assertEquals("Điện thoại", result.trang().getContent().get(0).tenDanhMuc());
        // Hãng mới chưa có sản phẩm vẫn có trong bộ lọc
        assertEquals(List.of("Apple", "Hãng mới"), result.hang());
    }

    private static DanhMuc dm(int id, String ten, boolean visible, DanhMuc parent) {
        var d = new DanhMuc();
        d.setId(id);
        d.setTenDanhMuc(ten);
        d.setHienThi(visible);
        d.setDanhMucCha(parent);
        return d;
    }

    private static ThuongHieu hang(int id, String ten) {
        var h = new ThuongHieu();
        h.setId(id);
        h.setTenThuongHieu(ten);
        return h;
    }

    private static SanPham sanPham(long id, DanhMuc dm, ThuongHieu h) {
        var sp = new SanPham();
        sp.setId(id);
        sp.setMaSanPham("SP" + id);
        sp.setTenSanPham("Sản phẩm " + id);
        sp.setDanhMuc(dm);
        sp.setThuongHieu(h);
        sp.setTrangThai(TrangThaiSanPham.DANG_BAN);
        return sp;
    }
}
