package fit.iuh.smartphone.service.khachhang.sanpham;

import fit.iuh.smartphone.dto.khachhang.sanpham.KetQuaLoc;
import fit.iuh.smartphone.dto.khachhang.sanpham.LocSanPhamForm;
import fit.iuh.smartphone.dto.khachhang.sanpham.SanPhamCardView;
import fit.iuh.smartphone.entity.sanpham.DanhMuc;
import fit.iuh.smartphone.entity.sanpham.PhanLoaiSanPham;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.sanpham.ThuongHieu;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Chốt hành vi của {@link CatalogService#timKiem}: lọc theo hãng / danh mục / phân khúc, lọc theo cùng 1 phiên bản
 * (giá, RAM, ROM, còn hàng, giảm giá), từ khóa không dấu, sắp xếp, phân trang và số liệu sidebar.
 *
 * Dữ liệu mẫu:
 * <pre>
 * Điện thoại(1) ─┬─ iPhone(2)   : SP1 iPhone 17   (Apple,   FLAGSHIP)  pb 8GB/256GB 30tr, tồn 5, Đen
 *                │                                                    pb 8GB/512GB 35tr→33tr, tồn 0, Trắng
 *                └─ Galaxy S(3) : SP2 Galaxy S25  (Samsung, FLAGSHIP)  pb 12GB/256GB 25tr→22tr, tồn 3, Xanh
 *                                 SP3 Galaxy A56  (Samsung, MID_RANGE) pb 8GB/128GB 10tr, tồn 10, Đen
 *                                 SP5 Galaxy cũ   (Samsung)            KHÔNG có phiên bản đang bán
 * Phụ kiện(10, ẨN) ─ Ốp(12)     : SP4 Ốp iPhone   (Apple)              pb 1tr  → bị ẩn theo danh mục
 * </pre>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CatalogServiceTimKiemTest {

    private static final int SIZE = 12;

    @Mock SanPhamRepository sanPhamRepo;
    @Mock PhienBanSanPhamRepository phienBanRepo;
    @Mock SanPhamNoiDungRepository noiDungRepo;
    @Mock DanhMucRepository danhMucRepo;
    @Mock ThuongHieuRepository thuongHieuRepo;
    @InjectMocks CatalogService catalog;

    @BeforeEach
    void setUp() {
        var apple = hang(1, "Apple");
        var samsung = hang(2, "Samsung");
        var dienThoai = dm(1, "Điện thoại", true, null);
        var iphone = dm(2, "iPhone", true, dienThoai);
        var galaxyS = dm(3, "Galaxy S", true, dienThoai);
        var phuKien = dm(10, "Phụ kiện", false, null);
        var op = dm(12, "Ốp lưng", true, phuKien);

        var sp1 = sp(1, "iPhone 17", apple, iphone, PhanLoaiSanPham.FLAGSHIP, "4.5", 10, 1);
        var sp2 = sp(2, "Galaxy S25", samsung, galaxyS, PhanLoaiSanPham.FLAGSHIP, "4.8", 5, 3);
        var sp3 = sp(3, "Galaxy A56", samsung, galaxyS, PhanLoaiSanPham.MID_RANGE, "4.8", 9, 2);
        var sp4 = sp(4, "Ốp iPhone", apple, op, null, "5", 1, 4);
        var sp5 = sp(5, "Galaxy cũ", samsung, galaxyS, null, "0", 0, 5);

        var pbs = List.of(
                pb(11, sp1, "8GB", "256GB", "30", null, 5, "Đen"),
                pb(12, sp1, "8GB", "512GB", "35", "33", 0, "Trắng"),
                pb(21, sp2, "12GB", "256GB", "25", "22", 3, "Xanh"),
                pb(31, sp3, "8GB", "128GB", "10", null, 10, "Đen"),
                pb(41, sp4, null, null, "1", null, 50, "Trong suốt"));

        when(sanPhamRepo.findAllByTrangThai(TrangThaiSanPham.DANG_BAN)).thenReturn(List.of(sp1, sp2, sp3, sp4, sp5));
        when(sanPhamRepo.timTenHangCoSanPham()).thenReturn(List.of("Apple", "Samsung"));
        when(phienBanRepo.findByDangBanTrueAndSanPhamTrangThai(TrangThaiSanPham.DANG_BAN)).thenReturn(pbs);
        when(noiDungRepo.findBySanPhamIdIn(any())).thenReturn(List.of());
        when(thuongHieuRepo.findAllByOrderByTenThuongHieuAsc()).thenReturn(List.of(apple, samsung));
        when(danhMucRepo.findById(3)).thenReturn(Optional.of(galaxyS));
    }

    @Test
    @DisplayName("Không lọc: bỏ sản phẩm thuộc danh mục ẩn và sản phẩm không có phiên bản đang bán")
    void khongLoc() {
        var kq = timKiem(new LocSanPhamForm());
        assertEquals(List.of("iPhone 17", "Galaxy S25", "Galaxy A56"), ten(kq));
        assertEquals(3, kq.trang().getTotalElements());
    }

    @Test
    @DisplayName("Lọc theo hãng (không phân biệt hoa thường, không dấu)")
    void locTheoHang() {
        var loc = new LocSanPhamForm();
        loc.setBrand(new ArrayList<>(List.of("samsung")));
        assertEquals(List.of("Galaxy S25", "Galaxy A56"), ten(timKiem(loc)));
    }

    @Test
    @DisplayName("Lọc theo danh mục cha lấy cả danh mục con; danh mục con chỉ lấy của nó")
    void locTheoDanhMuc() {
        var loc = new LocSanPhamForm();
        loc.setDm(1);
        assertEquals(3, timKiem(loc).trang().getTotalElements());

        loc = new LocSanPhamForm();
        loc.setDm(3);
        var kq = timKiem(loc);
        assertEquals(List.of("Galaxy S25", "Galaxy A56"), ten(kq));
        assertEquals("Galaxy S", kq.tenDanhMuc());
    }

    @Test
    @DisplayName("Lọc theo phân khúc")
    void locTheoPhanLoai() {
        var loc = new LocSanPhamForm();
        loc.setPhanLoai(new ArrayList<>(List.of("mid_range")));
        assertEquals(List.of("Galaxy A56"), ten(timKiem(loc)));
    }

    @Test
    @DisplayName("Giá + RAM phải khớp trên CÙNG 1 phiên bản; giá trên thẻ chỉ tính phiên bản khớp")
    void locTheoPhienBan() {
        var loc = new LocSanPhamForm();
        loc.setRam("8GB");
        loc.setGiaDen("31");
        var kq = timKiem(loc);
        assertEquals(List.of("iPhone 17", "Galaxy A56"), ten(kq));
        assertEquals(0, new BigDecimal("30000000").compareTo(the(kq, "iPhone 17").giaBanMin()));

        loc = new LocSanPhamForm();
        loc.setRam("12GB");
        loc.setGiaDen("20");
        assertEquals(List.of(), ten(timKiem(loc)));
    }

    @Test
    @DisplayName("Còn hàng + ROM: phiên bản 512GB hết hàng nên iPhone không khớp")
    void locConHang() {
        var loc = new LocSanPhamForm();
        loc.setRom("512GB");
        loc.setConHang(true);
        assertEquals(List.of(), ten(timKiem(loc)));

        loc = new LocSanPhamForm();
        loc.setGiamGia(true);
        assertEquals(List.of("iPhone 17", "Galaxy S25"), ten(timKiem(loc)));
    }

    @Test
    @DisplayName("Từ khóa không dấu, mọi từ phải xuất hiện (tên, hãng, danh mục, RAM/ROM/màu)")
    void timTheoTuKhoa() {
        var loc = new LocSanPhamForm();
        loc.setKeyword("galaxy");
        assertEquals(List.of("Galaxy S25", "Galaxy A56"), ten(timKiem(loc)));

        loc = new LocSanPhamForm();
        loc.setKeyword("iphone trang");
        assertEquals(List.of("iPhone 17"), ten(timKiem(loc)));

        loc = new LocSanPhamForm();
        loc.setKeyword("apple xanh");
        assertEquals(List.of(), ten(timKiem(loc)));
    }

    @Test
    @DisplayName("Sắp xếp theo giá, đánh giá, mới nhất")
    void sapXep() {
        var loc = new LocSanPhamForm();
        loc.setSort("gia-tang");
        assertEquals(List.of("Galaxy A56", "Galaxy S25", "iPhone 17"), ten(timKiem(loc)));

        loc = new LocSanPhamForm();
        loc.setSort("gia-giam");
        assertEquals(List.of("iPhone 17", "Galaxy S25", "Galaxy A56"), ten(timKiem(loc)));

        loc = new LocSanPhamForm();
        loc.setSort("rating");
        assertEquals(List.of("Galaxy A56", "Galaxy S25", "iPhone 17"), ten(timKiem(loc)));

        loc = new LocSanPhamForm();
        loc.setSort("moi");
        assertEquals(List.of("Galaxy S25", "Galaxy A56", "iPhone 17"), ten(timKiem(loc)));
    }

    @Test
    @DisplayName("Phân trang; số trang vượt quá thì về trang cuối")
    void phanTrang() {
        var loc = new LocSanPhamForm();
        loc.setPage(1);
        loc.chuanHoa();
        var kq = catalog.timKiem(loc, 2);
        assertEquals(List.of("Galaxy A56"), ten(kq));
        assertEquals(2, kq.trang().getTotalPages());

        loc = new LocSanPhamForm();
        loc.setPage(99);
        loc.chuanHoa();
        assertEquals(1, catalog.timKiem(loc, 2).trang().getNumber());
    }

    @Test
    @DisplayName("Lựa chọn cho bộ lọc lấy trên toàn bộ sản phẩm (không phụ thuộc hãng đang chọn); RAM, ROM sắp tăng dần")
    void luaChonBoLoc() {
        var loc = new LocSanPhamForm();
        loc.setBrand(new ArrayList<>(List.of("Apple")));
        var kq = timKiem(loc);

        assertEquals(List.of("Apple", "Samsung"), kq.hang());
        assertEquals(List.of("8GB", "12GB"), kq.rams());
        assertEquals(List.of("128GB", "256GB", "512GB"), kq.roms());
    }

    @Test
    @DisplayName("Sidebar hãng: ẩn hãng chỉ còn sản phẩm bị ẩn và hãng trong danh sách ẩn thủ công; hãng mới chưa có sản phẩm vẫn hiện")
    void hangBiAnTrongSidebar() {
        var apple = hang(1, "Apple");
        var samsung = hang(2, "Samsung");
        var xiaomi = hang(3, "Xiaomi");      // có sản phẩm nhưng không còn sản phẩm nào đang bán / hiện ra
        var anker = hang(9, "Anker");        // nằm trong HANG_AN_THU_CONG
        var hangMoi = hang(10, "Hãng mới");  // chưa có sản phẩm nào
        when(thuongHieuRepo.findAllByOrderByTenThuongHieuAsc()).thenReturn(List.of(anker, apple, hangMoi, samsung, xiaomi));
        when(sanPhamRepo.timTenHangCoSanPham()).thenReturn(List.of("Apple", "Samsung", "Xiaomi", "Anker"));

        var kq = timKiem(new LocSanPhamForm());

        assertEquals(List.of("Apple", "Hãng mới", "Samsung"), kq.hang());
    }

    // ===================== HELPERS =====================

    private KetQuaLoc timKiem(LocSanPhamForm loc) {
        loc.chuanHoa();
        return catalog.timKiem(loc, SIZE);
    }

    private static List<String> ten(KetQuaLoc kq) {
        return kq.trang().getContent().stream().map(SanPhamCardView::tenSanPham).toList();
    }

    private static SanPhamCardView the(KetQuaLoc kq, String ten) {
        return kq.trang().getContent().stream().filter(c -> c.tenSanPham().equals(ten)).findFirst().orElseThrow();
    }

    private static ThuongHieu hang(int id, String ten) {
        var h = new ThuongHieu();
        h.setId(id);
        h.setTenThuongHieu(ten);
        return h;
    }

    private static DanhMuc dm(int id, String ten, boolean hienThi, DanhMuc cha) {
        var d = new DanhMuc();
        d.setId(id);
        d.setTenDanhMuc(ten);
        d.setHienThi(hienThi);
        d.setDanhMucCha(cha);
        return d;
    }

    private static SanPham sp(long id, String ten, ThuongHieu h, DanhMuc d, PhanLoaiSanPham pl,
                              String diem, int soDanhGia, int ngayTao) {
        var s = new SanPham();
        s.setId(id);
        s.setMaSanPham("SP" + id);
        s.setTenSanPham(ten);
        s.setThuongHieu(h);
        s.setDanhMuc(d);
        s.setPhanLoai(pl);
        s.setTrangThai(TrangThaiSanPham.DANG_BAN);
        s.setDiemDanhGiaTb(new BigDecimal(diem));
        s.setSoDanhGia(soDanhGia);
        s.setNgayTao(LocalDateTime.of(2025, 1, 1, 0, 0).plusDays(ngayTao));
        return s;
    }

    private static PhienBanSanPham pb(long id, SanPham s, String ram, String rom, String giaTrieu, String giaGiamTrieu,
                                      int ton, String mau) {
        var p = new PhienBanSanPham();
        p.setId(id);
        p.setSanPham(s);
        p.setSku("SKU" + id);
        p.setRam(ram);
        p.setDungLuong(rom);
        p.setGia(new BigDecimal(giaTrieu).multiply(BigDecimal.valueOf(1_000_000)));
        p.setGiaGiam(giaGiamTrieu == null ? null : new BigDecimal(giaGiamTrieu).multiply(BigDecimal.valueOf(1_000_000)));
        p.setSoLuongTon(ton);
        p.setMauSac(mau);
        return p;
    }
}
