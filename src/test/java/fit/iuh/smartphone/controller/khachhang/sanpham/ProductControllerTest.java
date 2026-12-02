package fit.iuh.smartphone.controller.khachhang.sanpham;

import com.fasterxml.jackson.databind.ObjectMapper;
import fit.iuh.smartphone.config.hethong.GoiYProperties;
import fit.iuh.smartphone.dto.khachhang.sanpham.LocSanPhamForm;
import fit.iuh.smartphone.service.khachhang.sanpham.GoiYSanPhamService;
import fit.iuh.smartphone.service.khachhang.sanpham.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

/** Unit test cho ProductController: danh sách sản phẩm (/products) và so sánh sản phẩm. */
class ProductControllerTest {
    private ProductService productService;
    private TrangDanhSachSanPham trangDanhSach;
    private ProductController controller;

    @BeforeEach
    void setUp() {
        productService = mock(ProductService.class);
        trangDanhSach = mock(TrangDanhSachSanPham.class);
        var goiYService = mock(GoiYSanPhamService.class);
        controller = new ProductController(productService, goiYService, new GoiYProperties(), new ObjectMapper(), trangDanhSach);
    }

    @Test
    @DisplayName("/products: dựng trang danh sách, không bật hero của trang chủ")
    void danhSachSanPham() {
        var model = new ExtendedModelMap();
        var loc = new LocSanPhamForm();
        loc.setBrand(new ArrayList<>(List.of("Samsung")));
        when(trangDanhSach.hienThi(loc, false, model)).thenReturn(TrangDanhSachSanPham.VIEW);

        assertEquals("shop/home", controller.danhSach(loc, null, model));
        verify(trangDanhSach).hienThi(loc, false, model);
    }

    @Test
    @DisplayName("So sánh danh sách ID hợp lệ")
    void soSanhDanhSachId() {
        var model = new ExtendedModelMap();
        assertEquals("shop/compare", controller.soSanh("1,2,3", null, model));
        verify(productService).soSanh(List.of(1L, 2L, 3L));
        org.junit.jupiter.api.Assertions.assertTrue(model.containsAttribute("ss"));
    }

    @Test
    @DisplayName("Loại bỏ ID trùng và ID không hợp lệ")
    void boIdTrungVaRac() {
        controller.soSanh("1,abc, 1,2,-", null, new ExtendedModelMap());
        verify(productService).soSanh(List.of(1L, 2L));
    }

    @Test
    @DisplayName("Chỉ nhận tối đa ba sản phẩm để so sánh")
    void gioiHanBaSanPham() {
        controller.soSanh("1,2,3", 4L, new ExtendedModelMap());
        verify(productService).soSanh(List.of(1L, 2L, 3L));
    }

    @Test
    @DisplayName("Thêm ID mới vào danh sách so sánh")
    void themSanPhamVaoSoSanh() {
        controller.soSanh("1,2", 3L, new ExtendedModelMap());
        verify(productService).soSanh(List.of(1L, 2L, 3L));
    }
}
