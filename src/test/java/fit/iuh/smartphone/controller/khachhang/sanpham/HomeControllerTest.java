package fit.iuh.smartphone.controller.khachhang.sanpham;

import fit.iuh.smartphone.config.hethong.GoiYProperties;
import fit.iuh.smartphone.dto.khachhang.sanpham.KetQuaLoc;
import fit.iuh.smartphone.dto.khachhang.sanpham.LocSanPhamForm;
import fit.iuh.smartphone.service.khachhang.sanpham.CatalogService;
import fit.iuh.smartphone.service.khachhang.sanpham.GoiYSanPhamService;
import fit.iuh.smartphone.service.khachhang.theodoi.TrackingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Trang chu + danh sach san pham cho Guest: cua so phan trang va viec bo qua tham so sai. */
@ExtendWith(MockitoExtension.class)
class HomeControllerTest {

    @Mock CatalogService catalogService;
    @Mock TrackingService trackingService;
    @Mock GoiYSanPhamService goiYSanPhamService;
    @Mock GoiYProperties goiYProps;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        var controller = new HomeController(catalogService, trackingService, goiYSanPhamService, goiYProps);
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void donDep() {
        SecurityContextHolder.clearContext();
    }

    private static KetQuaLoc ketQuaRong() {
        return new KetQuaLoc(new PageImpl<>(List.of()), List.of(), List.of(), List.of(), List.of(), null);
    }

    // ---------- cuaSoTrang ----------

    @Test
    void cuaSoTrangItHon7TrangHienDayDu() {
        assertEquals(List.of(), HomeController.cuaSoTrang(0, 0));
        assertEquals(List.of(0), HomeController.cuaSoTrang(0, 1));
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6), HomeController.cuaSoTrang(3, 7));
    }

    @Test
    void cuaSoTrangONhieuTrangDangODauHienTrangDauVaDauBaCham() {
        assertEquals(List.of(0, 1, 2, 3, -1, 9), HomeController.cuaSoTrang(0, 10));
        assertEquals(List.of(0, 1, 2, 3, -1, 9), HomeController.cuaSoTrang(2, 10));
    }

    @Test
    void cuaSoTrangODuaCoBaChamHaiBen() {
        assertEquals(List.of(0, -1, 4, 5, 6, -1, 9), HomeController.cuaSoTrang(5, 10));
    }

    @Test
    void cuaSoTrangODuoiCoBaChamBenTrai() {
        assertEquals(List.of(0, -1, 6, 7, 8, 9), HomeController.cuaSoTrang(7, 10));
        assertEquals(List.of(0, -1, 6, 7, 8, 9), HomeController.cuaSoTrang(9, 10));
    }

    @Test
    void cuaSoTrangLuonCoTrangDauVaTrangCuoi() {
        for (int hienTai = 0; hienTai < 20; hienTai++) {
            var ds = HomeController.cuaSoTrang(hienTai, 20);
            assertEquals(0, ds.get(0));
            assertEquals(19, ds.get(ds.size() - 1));
            assertTrue(ds.contains(hienTai), "Phai co trang hien tai " + hienTai);
        }
    }

    // ---------- GET /products ----------

    @Test
    void danhSachSanPhamChoGuestTraViewVaGiuTuKhoa() throws Exception {
        when(catalogService.timKiem(any(LocSanPhamForm.class), eq(12))).thenReturn(ketQuaRong());

        mvc.perform(get("/products").param("keyword", "iphone").param("brand", "Apple"))
                .andExpect(status().isOk())
                .andExpect(view().name("shop/home"))
                .andExpect(model().attribute("keyword", "iphone"))
                .andExpect(model().attribute("dangLoc", true))
                .andExpect(model().attribute("hienHero", false));

        var captor = ArgumentCaptor.forClass(LocSanPhamForm.class);
        verify(catalogService).timKiem(captor.capture(), eq(12));
        assertEquals(List.of("Apple"), captor.getValue().getBrand());
    }

    @Test
    void thamSoSaiKieuKhongGay400VaBiBoQua() throws Exception {
        when(catalogService.timKiem(any(LocSanPhamForm.class), eq(12))).thenReturn(ketQuaRong());

        mvc.perform(get("/products").param("page", "abc").param("dm", "xyz").param("sort", "hack"))
                .andExpect(status().isOk())
                .andExpect(view().name("shop/home"));

        var captor = ArgumentCaptor.forClass(LocSanPhamForm.class);
        verify(catalogService).timKiem(captor.capture(), eq(12));
        assertEquals(0, captor.getValue().getPage());
        assertEquals(LocSanPhamForm.SORT_MAC_DINH, captor.getValue().getSort());
    }

    // ---------- GET / ----------

    @Test
    void trangChuGuestKhongLocHienHeroVaGoiYBanChay() throws Exception {
        when(goiYProps.getSoTrangChu()).thenReturn(8);
        when(trackingService.sanPhamVuaXem(any(), any())).thenReturn(List.of());
        when(goiYSanPhamService.coTheThich(List.of(), 8)).thenReturn(List.of());
        when(catalogService.timKiem(any(LocSanPhamForm.class), eq(12))).thenReturn(ketQuaRong());

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("shop/home"))
                .andExpect(model().attribute("hienHero", true))
                .andExpect(model().attribute("tieuDeGoiY", "Sản phẩm bán chạy"));

        verify(goiYSanPhamService).banChay(8);
    }
}
