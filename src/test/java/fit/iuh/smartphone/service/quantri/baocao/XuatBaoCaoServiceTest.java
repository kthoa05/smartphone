package fit.iuh.smartphone.service.quantri.baocao;

import fit.iuh.smartphone.service.chung.NghiepVuException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** Unit test xuất báo cáo CSV (đặc tả 2.4.7). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class XuatBaoCaoServiceTest {

    @Mock AdminReportService reports;
    XuatBaoCaoService service;
    AdminReportService.Period p = new AdminReportService.Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "THANG");

    @BeforeEach
    void setUp() {
        service = new XuatBaoCaoService(reports);
        var s = new AdminReportService.Series(List.of("11/2026"), List.of(4L));
        when(reports.orders(p)).thenReturn(new AdminReportService.OrderReport(4, 1, 1, 1, 1, s,
                List.of("Chờ xác nhận", "Đã hủy"), List.of(1L, 1L), Map.of()));
        when(reports.revenue(p)).thenReturn(new AdminReportService.RevenueReport(BigDecimal.valueOf(25_000_000), 1,
                new AdminReportService.MoneySeries(List.of("11/2026"), List.of(BigDecimal.valueOf(25_000_000))), List.of(1L)));
        when(reports.top(any(), any(), any(), anyInt())).thenReturn(List.of(
                new AdminReportService.TopProduct(1L, "SP001", "=HYPERLINK(\"x\")", null, "Điện thoại", "Apple, Inc", 3L, BigDecimal.valueOf(9_000_000))));
        when(reports.customers(p)).thenReturn(new AdminReportService.CustomerReport(2, 50, s, List.of("Đồng"), List.of(50L)));
        when(reports.returns(p)).thenReturn(new AdminReportService.ReturnReport(1, 0, 1, BigDecimal.valueOf(2_000_000), s,
                List.of("Hoàn tất"), List.of(1L)));
    }

    @Test
    @DisplayName("File bắt đầu bằng BOM UTF-8 để Excel đọc đúng tiếng Việt, tên file theo loại + khoảng ngày")
    void bomVaTenFile() {
        var f = service.xuat("don-hang", p, null, null, 5);

        assertEquals("thong-ke-don-hang_2026-11-01_2026-11-30.csv", f.tenFile());
        assertArrayEquals(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}, Arrays.copyOf(f.noiDung(), 3));
        var text = noiDung(f);
        assertTrue(text.contains("Tổng đơn,4"));
        assertTrue(text.contains("Tỷ lệ hủy (%),25.0"));
        assertTrue(text.contains("11/2026,4"));
    }

    @Test
    @DisplayName("Tên sản phẩm bắt đầu bằng = bị thêm dấu ' (chống chèn công thức Excel); có dấu phẩy thì bọc ngoặc kép")
    void chongChenCongThuc() {
        var text = noiDung(service.xuat("ban-chay", p, null, null, 5));

        assertTrue(text.contains("\"'=HYPERLINK(\"\"x\"\")\""), text);
        assertTrue(text.contains("\"Apple, Inc\""));
        assertTrue(text.contains("1,SP001,"));
    }

    @Test
    @DisplayName("Báo cáo tổng hợp gồm đủ 4 phần")
    void tongHop() {
        var text = noiDung(service.xuat("tong-hop", p, null, null, 5));

        assertTrue(text.contains("[ĐƠN HÀNG]"));
        assertTrue(text.contains("[DOANH THU"));
        assertTrue(text.contains("[SẢN PHẨM BÁN CHẠY (Top 10)]"));
        assertTrue(text.contains("[KHÁCH HÀNG]"));
        assertTrue(text.contains("[YÊU CẦU ĐỔI / TRẢ]"));
        assertTrue(text.contains("Tiền đã hoàn (VND),2000000"));
    }

    @Test
    @DisplayName("Loại báo cáo không hỗ trợ -> báo lỗi, không đọc số liệu")
    void loaiKhongHopLe() {
        assertThrows(NghiepVuException.class, () -> service.xuat("tai-khoan", p, null, null, 5));
        verifyNoInteractions(reports);
    }

    private static String noiDung(XuatBaoCaoService.FileBaoCao f) {
        return new String(f.noiDung(), 3, f.noiDung().length - 3, StandardCharsets.UTF_8);
    }
}
