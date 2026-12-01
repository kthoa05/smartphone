package fit.iuh.smartphone.service.khachhang.sanpham;

import fit.iuh.smartphone.entity.danhgia.DanhGia;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.sanpham.DanhMuc;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.sanpham.ThuongHieu;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.repository.danhgia.DanhGiaRepository;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.repository.khuyenmai.KhuyenMaiRepository;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Chi tiet san pham, so sanh va gui danh gia. GET chi tiet / so sanh la cong khai (Guest xem duoc);
 * gui danh gia chi danh cho khach da nhan hang. Test tap trung vao truong hop loi va truong hop bien.
 */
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

    // ---------- du lieu mau ----------

    private static DanhMuc danhMuc(int id, boolean hienThi, DanhMuc cha) {
        var d = new DanhMuc();
        d.setId(id);
        d.setTenDanhMuc("Danh muc " + id);
        d.setHienThi(hienThi);
        d.setDanhMucCha(cha);
        return d;
    }

    private static SanPham sanPham(long id, DanhMuc dm) {
        var h = new ThuongHieu();
        h.setId(1);
        h.setTenThuongHieu("Apple");
        var sp = new SanPham();
        sp.setId(id);
        sp.setTenSanPham("San pham " + id);
        sp.setThuongHieu(h);
        sp.setDanhMuc(dm);
        sp.setTrangThai(TrangThaiSanPham.DANG_BAN);
        return sp;
    }

    private static String chuoi(int doDai) {
        return "x".repeat(doDai);
    }

    // =================== chiTiet ===================

    @Test
    void chiTietSanPhamKhongTonTaiHoacKhongDangBanTra404() {
        when(sanPhamRepository.findByIdAndTrangThai(99L, TrangThaiSanPham.DANG_BAN)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class, () -> service.chiTiet(99L, null, null));

        assertEquals(HttpStatus.NOT_FOUND.value(), ex.getStatusCode().value());
        assertEquals("Không tìm thấy sản phẩm", ex.getReason());
    }

    @Test
    void chiTietSanPhamThuocDanhMucBiAnTra404DuTruyCapBangUrlTrucTiep() {
        var dm = danhMuc(2, false, null);
        when(sanPhamRepository.findByIdAndTrangThai(5L, TrangThaiSanPham.DANG_BAN))
                .thenReturn(Optional.of(sanPham(5, dm)));

        var ex = assertThrows(ResponseStatusException.class, () -> service.chiTiet(5L, null, null));

        assertEquals(404, ex.getStatusCode().value());
        assertEquals("Danh mục sản phẩm đang bị ẩn", ex.getReason());
    }

    @Test
    void chiTietDanhMucConHienNhungDanhMucChaBiAnCungTra404() {
        var cha = danhMuc(1, false, null);
        var con = danhMuc(2, true, cha);
        when(sanPhamRepository.findByIdAndTrangThai(5L, TrangThaiSanPham.DANG_BAN))
                .thenReturn(Optional.of(sanPham(5, con)));

        var ex = assertThrows(ResponseStatusException.class, () -> service.chiTiet(5L, null, null));

        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    void chiTietDuLieuLoiTaoVongDanhMucCungTra404KhongLapVoHan() {
        var a = danhMuc(1, true, null);
        var b = danhMuc(2, true, a);
        a.setDanhMucCha(b); // vong a -> b -> a
        when(sanPhamRepository.findByIdAndTrangThai(5L, TrangThaiSanPham.DANG_BAN))
                .thenReturn(Optional.of(sanPham(5, b)));

        assertThrows(ResponseStatusException.class, () -> service.chiTiet(5L, null, null));
    }

    @Test
    void chiTietSanPhamChuaCoPhienBanDangBanTra404() {
        var dm = danhMuc(2, true, null);
        var sp = sanPham(5, dm);
        var pbNgung = new PhienBanSanPham();
        pbNgung.setId(50L);
        pbNgung.setSanPham(sp);
        pbNgung.setDangBan(false);
        when(sanPhamRepository.findByIdAndTrangThai(5L, TrangThaiSanPham.DANG_BAN)).thenReturn(Optional.of(sp));
        when(phienBanRepository.findBySanPhamIdOrderByGiaAsc(5L)).thenReturn(List.of(pbNgung));

        var ex = assertThrows(ResponseStatusException.class, () -> service.chiTiet(5L, null, null));

        assertEquals(404, ex.getStatusCode().value());
        assertEquals("Sản phẩm chưa có phiên bản đang bán", ex.getReason());
    }

    // =================== guiDanhGia: validate ===================

    @Test
    void danhGiaSoSaoNgoai1Den5BiTuChoi() {
        for (var sao : new int[]{0, 6, -1}) {
            var ex = assertThrows(NghiepVuException.class,
                    () -> service.guiDanhGia(1L, 5L, sao, "San pham dung rat tot, dang mua"));
            assertEquals("Số sao phải từ 1 đến 5", ex.getMessage());
        }
        verifyNoInteractions(chiTietDonHangRepository);
    }

    @Test
    void danhGiaBinhLuanQuaNganHoacNullBiTuChoi() {
        for (var binhLuan : new String[]{null, "", "ngan", "  123456789  "}) {
            var ex = assertThrows(NghiepVuException.class, () -> service.guiDanhGia(1L, 5L, 5, binhLuan));
            assertEquals("Nội dung đánh giá cần ít nhất 10 ký tự", ex.getMessage());
        }
        verifyNoInteractions(chiTietDonHangRepository);
    }

    @Test
    void danhGiaBinhLuanDungDoDaiToiThieuDuocChapNhanDenBuocKiemTraDonHang() {
        when(chiTietDonHangRepository.timDongChoDanhGia(1L, 5L, TrangThaiDonHang.DA_GIAO)).thenReturn(List.of());

        // 10 ky tu sau khi trim -> qua buoc validate, dung o buoc "chua mua hang"
        var ex = assertThrows(NghiepVuException.class, () -> service.guiDanhGia(1L, 5L, 5, "  " + chuoi(10) + "  "));

        assertTrue(ex.getMessage().contains("đã mua và đã nhận hàng"));
    }

    @Test
    void danhGiaBinhLuanQua2000KyTuBiTuChoi() {
        var ex = assertThrows(NghiepVuException.class, () -> service.guiDanhGia(1L, 5L, 5, chuoi(2001)));
        assertEquals("Nội dung đánh giá tối đa 2000 ký tự", ex.getMessage());
    }

    @Test
    void danhGiaChuaMuaHoacDaDanhGiaRoiThiBiTuChoiVaKhongLuu() {
        when(chiTietDonHangRepository.timDongChoDanhGia(1L, 5L, TrangThaiDonHang.DA_GIAO)).thenReturn(List.of());

        var ex = assertThrows(NghiepVuException.class,
                () -> service.guiDanhGia(1L, 5L, 4, "San pham dung rat tot, dang mua"));

        assertTrue(ex.getMessage().contains("đã mua và đã nhận hàng"));
        verify(danhGiaRepository, never()).saveAndFlush(any());
    }

    // =================== guiDanhGia: thanh cong ===================

    @Test
    void danhGiaThanhCongLuuDanhGiaVaCapNhatDiemTrungBinhCuaSanPham() {
        var dong = new ChiTietDonHang();
        dong.setId(300L);
        var khach = new KhachHang();
        khach.setTaiKhoanId(1L);
        var sp = sanPham(5, danhMuc(2, true, null));
        when(chiTietDonHangRepository.timDongChoDanhGia(1L, 5L, TrangThaiDonHang.DA_GIAO)).thenReturn(List.of(dong));
        when(khachHangRepository.getReferenceById(1L)).thenReturn(khach);
        when(sanPhamRepository.findById(5L)).thenReturn(Optional.of(sp));
        when(danhGiaRepository.diemTrungBinh(5L)).thenReturn(4.5);
        when(danhGiaRepository.countBySanPhamIdAndHienThiTrue(5L)).thenReturn(2L);

        service.guiDanhGia(1L, 5L, 5, "  San pham dung rat tot, dang mua  ");

        var captor = ArgumentCaptor.forClass(DanhGia.class);
        verify(danhGiaRepository).saveAndFlush(captor.capture());
        var dg = captor.getValue();
        assertEquals(300L, dg.getChiTietDonHangId());
        assertEquals(1L, dg.getKhachHangId());
        assertEquals(5L, dg.getSanPhamId());
        assertEquals(5, dg.getSoSao());
        assertEquals("San pham dung rat tot, dang mua", dg.getBinhLuan());
        assertEquals(new BigDecimal("4.50"), sp.getDiemDanhGiaTb());
        assertEquals(2, sp.getSoDanhGia());
    }

    // =================== soSanh ===================

    /** Khi danh sach chon < 3 san pham, service goi them findByTrangThai de lay danh sach "them san pham". */
    private void choPhepLayDanhSachThem() {
        when(sanPhamRepository.findByTrangThai(eq(TrangThaiSanPham.DANG_BAN), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
    }

    @Test
    void soSanhKhongCoIdThiTraBangRong() {
        choPhepLayDanhSachThem();

        var kq = service.soSanh(List.of());

        assertTrue(kq.rong());
        assertFalse(kq.duToiDa());
        assertEquals("", kq.idsCsv());
        assertTrue(kq.nhoms().isEmpty());
    }

    @Test
    void soSanhBoQuaIdKhongTonTaiHoacKhongDangBan() {
        choPhepLayDanhSachThem();
        var dm = danhMuc(2, true, null);
        when(sanPhamRepository.findByIdInAndTrangThai(List.of(1L, 2L), TrangThaiSanPham.DANG_BAN))
                .thenReturn(List.of(sanPham(1, dm)));

        var kq = service.soSanh(List.of(1L, 2L));

        assertEquals(1, kq.cots().size());
        assertEquals(1L, kq.cots().get(0).id());
        assertEquals("1", kq.idsCsv());
    }

    @Test
    void soSanhToiDa3SanPhamDuIdGuiLenNhieuHon() {
        var dm = danhMuc(2, true, null);
        when(sanPhamRepository.findByIdInAndTrangThai(List.of(1L, 2L, 3L), TrangThaiSanPham.DANG_BAN))
                .thenReturn(List.of(sanPham(3, dm), sanPham(1, dm), sanPham(2, dm)));

        var kq = service.soSanh(List.of(1L, 2L, 3L, 4L, 5L));

        assertEquals(3, kq.cots().size());
        assertTrue(kq.duToiDa());
        // giu dung thu tu khach chon, khong theo thu tu CSDL tra ve
        assertEquals(List.of(1L, 2L, 3L), kq.cots().stream().map(c -> c.id()).toList());
        assertEquals("1,2,3", kq.idsCsv());
        // da du 3 san pham thi khong de nghi them san pham nua
        assertTrue(kq.luaChon().isEmpty());
        // link "Go" cua cot 1 giu lai 2 san pham con lai
        assertEquals("2,3", kq.cots().get(0).idsKhiBo());
    }

    @Test
    void soSanhDeNghiThemSanPhamKhacKhiChuaDu3() {
        var dm = danhMuc(2, true, null);
        when(sanPhamRepository.findByIdInAndTrangThai(List.of(1L), TrangThaiSanPham.DANG_BAN))
                .thenReturn(List.of(sanPham(1, dm)));
        when(sanPhamRepository.findByTrangThai(eq(TrangThaiSanPham.DANG_BAN), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sanPham(1, dm), sanPham(7, dm))));

        var kq = service.soSanh(List.of(1L));

        // san pham da chon (1) khong lap lai trong danh sach de nghi
        assertEquals(1, kq.luaChon().size());
        assertEquals(7L, kq.luaChon().get(0).id());
    }
}
