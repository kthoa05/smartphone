package fit.iuh.smartphone.service.khachhang.taikhoan;

import fit.iuh.smartphone.entity.sanpham.DanhMuc;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerMenuServiceTest {
    @Mock DanhMucRepository danhMucRepo;
    @InjectMocks CustomerMenuService service;

    @Test
    void danhMucMoiHienThiDuocHienThiNgayVaDungThuTuChaCon() {
        DanhMuc dienThoai = dm(1, "Điện thoại", true, null);
        DanhMuc iphone = dm(2, "iPhone", true, dienThoai);
        DanhMuc phuKienAn = dm(3, "Phụ kiện ẩn", false, null);
        DanhMuc conCuaDanhMucAn = dm(4, "Con bị ẩn", true, phuKienAn);
        when(danhMucRepo.findAll(CustomerMenuService.THU_TU_DANH_MUC))
                .thenReturn(List.of(dienThoai, iphone, phuKienAn, conCuaDanhMucAn));

        var menu = service.danhMucs();
        assertEquals(2, menu.size());
        assertEquals("Điện thoại", menu.get(0).ten());
        assertEquals(0, menu.get(0).cap());
        assertEquals("iPhone", menu.get(1).ten());
        assertEquals(1, menu.get(1).cap());
    }

    @Test
    void danhMucConGiuNguyenThuTuTheoTenDoCSDLTraVe() {
        DanhMuc dienThoai = dm(1, "Điện thoại", true, null);
        DanhMuc galaxyA = dm(15, "Galaxy A", true, dienThoai);
        DanhMuc galaxyS = dm(3, "Galaxy S", true, dienThoai);
        DanhMuc galaxyZ = dm(14, "Galaxy Z (máy gập)", true, dienThoai);
        when(danhMucRepo.findAll(CustomerMenuService.THU_TU_DANH_MUC))
                .thenReturn(List.of(dienThoai, galaxyA, galaxyS, galaxyZ));

        var ten = service.danhMucs().stream().map(CustomerMenuService.DanhMucMenu::ten).toList();
        assertEquals(List.of("Điện thoại", "Galaxy A", "Galaxy S", "Galaxy Z (máy gập)"), ten);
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