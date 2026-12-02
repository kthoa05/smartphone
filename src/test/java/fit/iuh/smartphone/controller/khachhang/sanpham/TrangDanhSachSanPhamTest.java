package fit.iuh.smartphone.controller.khachhang.sanpham;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Unit test cho logic phân trang của TrangDanhSachSanPham (dùng chung cho "/" và "/products"). */
class TrangDanhSachSanPhamTest {
    @Test
    @DisplayName("Tổng số trang <= 7: hiển thị đầy đủ các trang")
    void hienThiTatCaTrangKhiItTrang() {
        assertEquals(List.of(0, 1, 2, 3, 4), TrangDanhSachSanPham.cuaSoTrang(2, 5));
    }

    @Test
    @DisplayName("Ở đầu danh sách dài: có dấu ... và các trang đầu")
    void hienThiCuaSoTrangDau() {
        assertEquals(List.of(0, 1, 2, 3, 4, -1, 9), TrangDanhSachSanPham.cuaSoTrang(0, 10));
    }

    @Test
    @DisplayName("Ở giữa danh sách dài: có dấu ... hai phía")
    void hienThiCuaSoTrangGiua() {
        assertEquals(List.of(0, -1, 4, 5, 6, -1, 9), TrangDanhSachSanPham.cuaSoTrang(5, 10));
    }

    @Test
    @DisplayName("Ở cuối danh sách dài: hiển thị các trang cuối")
    void hienThiCuaSoTrangCuoi() {
        assertEquals(List.of(0, -1, 5, 6, 7, 8, 9), TrangDanhSachSanPham.cuaSoTrang(9, 10));
    }
}
