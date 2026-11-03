package fit.iuh.smartphone.service;

import fit.iuh.smartphone.entity.DanhMuc;
import fit.iuh.smartphone.entity.ThuongHieu;
import fit.iuh.smartphone.repository.DanhMucRepository;
import fit.iuh.smartphone.repository.ThuongHieuRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerMenuServiceTest {
    @Mock DanhMucRepository danhMucRepo;
    @Mock ThuongHieuRepository thuongHieuRepo;
    @Mock CatalogService catalogService;
    @InjectMocks CustomerMenuService service;

    @Test
    void danhMucMoiHienThiDuocHienThiNgayVaDungThuTuChaCon() {
        DanhMuc dienThoai = dm(1, "Điện thoại", true, null);
        DanhMuc iphone = dm(2, "iPhone", true, dienThoai);
        DanhMuc phuKienAn = dm(3, "Phụ kiện ẩn", false, null);
        DanhMuc conCuaDanhMucAn = dm(4, "Con bị ẩn", true, phuKienAn);
        when(danhMucRepo.findAll(Sort.by("id")))
                .thenReturn(List.of(dienThoai, iphone, phuKienAn, conCuaDanhMucAn));

        var menu = service.danhMucs();
        assertEquals(2, menu.size());
        assertEquals("Điện thoại", menu.get(0).ten());
        assertEquals(0, menu.get(0).cap());
        assertEquals("iPhone", menu.get(1).ten());
        assertEquals(1, menu.get(1).cap());
    }

    @Test
    void thuongHieuMoiChuaCoSanPhamVanHienThi() {
        ThuongHieu hang = new ThuongHieu();
        hang.setId(88);
        hang.setTenThuongHieu("Hãng mới");
        when(thuongHieuRepo.findAllByOrderByTenThuongHieuAsc()).thenReturn(List.of(hang));
        assertEquals("Hãng mới", service.thuongHieus().get(0).ten());
    }

    @Test
    void hangChiConSanPhamBiAnKhongHienThiTrongMenu() {
        ThuongHieu anker = new ThuongHieu();
        anker.setId(9);
        anker.setTenThuongHieu("Anker");
        ThuongHieu apple = new ThuongHieu();
        apple.setId(1);
        apple.setTenThuongHieu("Apple");
        when(thuongHieuRepo.findAllByOrderByTenThuongHieuAsc()).thenReturn(List.of(anker, apple));
        when(catalogService.hangBiAn()).thenReturn(java.util.Set.of("Anker"));

        var menu = service.thuongHieus();
        assertEquals(1, menu.size());
        assertEquals("Apple", menu.get(0).ten());
    }

    private static DanhMuc dm(int id, String ten, boolean hienThi, DanhMuc cha) {
        DanhMuc d = new DanhMuc();
        d.setId(id);
        d.setTenDanhMuc(ten);
        d.setHienThi(hienThi);
        d.setDanhMucCha(cha);
        return d;
    }
}