package fit.iuh.smartphone.controller.quantri.baocao;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import fit.iuh.smartphone.service.quantri.baocao.AdminReportService;
import fit.iuh.smartphone.service.quantri.baocao.XuatBaoCaoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@WebMvcTest(AdminReportsController.class)
@Import(SecurityConfig.class)
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class AdminReportsControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean AdminReportService reports;
    @MockitoBean DanhMucRepository danhMucRepo;
    @MockitoBean ThuongHieuRepository thuongHieuRepo;
    @MockitoBean XuatBaoCaoService xuatBaoCao;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    @Test
    @DisplayName("GET /admin/thong-ke -> redirect trang mac dinh")
    void index() throws Exception {
        mvc.perform(get("/admin/thong-ke").with(adminAuth()))
                .andExpect(redirectedUrl("/admin/thong-ke/don-hang"));
    }

    @Test
    @DisplayName("GET /admin/thong-ke/don-hang -> hien thi bao cao don hang")
    void orders() throws Exception {
        var p = new AdminReportService.Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "NGAY");
        when(reports.period(any(), any(), any())).thenReturn(p);
        when(reports.orders(p)).thenReturn(new AdminReportService.OrderReport(
                20, 2, 5, 12, 1,
                new AdminReportService.Series(List.of("01/11/2026"), List.of(20L)),
                List.of("Cho"), List.of(2L), Map.of("Cho", 2L)));

        mvc.perform(get("/admin/thong-ke/don-hang")
                        .with(adminAuth())
                        .param("tu", "2026-11-01")
                        .param("den", "2026-11-30")
                        .param("nhom", "NGAY"))
                .andExpect(view().name("admin/report-orders"))
                .andExpect(model().attributeExists("tu", "den", "nhom", "report"));
    }

    @Test
    @DisplayName("GET /admin/thong-ke/doanh-thu -> tinh thuoc tinh tong hop")
    void revenue() throws Exception {
        var p = new AdminReportService.Period(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 30), "NGAY");
        when(reports.period(any(), any(), any())).thenReturn(p);
        when(reports.revenue(p)).thenReturn(new AdminReportService.RevenueReport(
                BigDecimal.valueOf(900000), 3,
                new AdminReportService.MoneySeries(
                        List.of("30/11/2026", "01/12/2026"),
                        List.of(BigDecimal.valueOf(600000), BigDecimal.valueOf(0))),
                List.of(3L, 0L)
        ));

        mvc.perform(get("/admin/thong-ke/doanh-thu").with(adminAuth()).param("tu", "2026-11-30").param("den", "2026-11-30"))
                .andExpect(view().name("admin/report-revenue"))
                .andExpect(model().attributeExists("report", "singleDay", "averageRevenue", "revenuePeaks", "activePeriods"));
    }

    @Test
    @DisplayName("GET /admin/thong-ke/ban-chay -> top 10 + bo loc")
    void top() throws Exception {
        var p = new AdminReportService.Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "THANG");
        when(reports.period(any(), any(), any())).thenReturn(p);
        when(danhMucRepo.findAll()).thenReturn(List.of());
        when(thuongHieuRepo.findAllByOrderByTenThuongHieuAsc()).thenReturn(List.of());
        when(reports.top(p, 1, 2, 10)).thenReturn(List.of(
                new AdminReportService.TopProduct(1L, "SP1", "iPhone", "a.jpg", "Phone", "Apple", 9L, BigDecimal.valueOf(9000000))
        ));

        mvc.perform(get("/admin/thong-ke/ban-chay")
                        .with(adminAuth())
                        .param("tu", "2026-11-01")
                        .param("den", "2026-11-30")
                        .param("nhom", "THANG")
                        .param("danhMucId", "1")
                        .param("thuongHieuId", "2")
                        .param("top", "10"))
                .andExpect(view().name("admin/report-top"))
                .andExpect(model().attributeExists("rows", "topNames", "topQuantities", "topTotalQuantity", "topRevenue", "topAverageQuantity"));
    }

    @Test
    @DisplayName("Nhap ngay khong hop le -> fallback period mac dinh + hien error")
    void fallbackWhenPeriodError() throws Exception {
        var fallback = new AdminReportService.Period(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), "NGAY");
        when(reports.period(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1), "NGAY"))
                .thenThrow(new NghiepVuException("Ngay bat dau phai truoc ngay ket thuc."));
        when(reports.period(null, null, "NGAY")).thenReturn(fallback);
        when(reports.orders(fallback)).thenReturn(new AdminReportService.OrderReport(
                0, 0, 0, 0, 0,
                new AdminReportService.Series(List.of(), List.of()),
                List.of(), List.of(), Map.of()));

        mvc.perform(get("/admin/thong-ke/don-hang")
                        .with(adminAuth())
                        .param("tu", "2026-12-10")
                        .param("den", "2026-12-01")
                        .param("nhom", "NGAY"))
                .andExpect(view().name("admin/report-orders"))
                .andExpect(model().attributeExists("error"))
                .andExpect(model().attribute("nhom", "NGAY"));
    }

    @Test
    @DisplayName("GET /admin/thong-ke/khach-hang -> khach moi, khach theo hang, doi/tra")
    void customers() throws Exception {
        var p = new AdminReportService.Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "NGAY");
        when(reports.period(any(), any(), any())).thenReturn(p);
        var s = new AdminReportService.Series(List.of("01/11/2026"), List.of(1L));
        when(reports.customers(p)).thenReturn(new AdminReportService.CustomerReport(1, 10, s, List.of("Đồng"), List.of(10L)));
        when(reports.returns(p)).thenReturn(new AdminReportService.ReturnReport(0, 0, 0, BigDecimal.ZERO, s,
                List.of("Chờ xét duyệt"), List.of(0L)));

        mvc.perform(get("/admin/thong-ke/khach-hang").with(adminAuth()))
                .andExpect(view().name("admin/report-customers"))
                .andExpect(model().attributeExists("kh", "dt", "tu", "den"));
    }

    @Test
    @DisplayName("GET /admin/thong-ke/xuat -> tai file CSV kem ten file")
    void exportCsv() throws Exception {
        var p = new AdminReportService.Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "NGAY");
        when(reports.period(any(), any(), any())).thenReturn(p);
        when(xuatBaoCao.xuat(eq("don-hang"), eq(p), any(), any(), eq(5)))
                .thenReturn(new XuatBaoCaoService.FileBaoCao("thong-ke-don-hang_2026-11-01_2026-11-30.csv", "a,b".getBytes()));

        mvc.perform(get("/admin/thong-ke/xuat").with(adminAuth()).param("loai", "don-hang")
                        .param("tu", "2026-11-01").param("den", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("thong-ke-don-hang_2026-11-01_2026-11-30.csv")))
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
    }

    @Test
    @DisplayName("Loai bao cao la -> 400, khong xuat file")
    void exportLoaiKhongHopLe() throws Exception {
        var p = new AdminReportService.Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "NGAY");
        when(reports.period(any(), any(), any())).thenReturn(p);

        mvc.perform(get("/admin/thong-ke/xuat").with(adminAuth()).param("loai", "mat-khau"))
                .andExpect(status().isBadRequest());
        verify(xuatBaoCao, never()).xuat(any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    @DisplayName("Khong phai admin -> khong tai duoc bao cao")
    void exportCanQuyenAdmin() throws Exception {
        mvc.perform(get("/admin/thong-ke/xuat").param("loai", "don-hang"))
                .andExpect(status().is3xxRedirection());
        verify(xuatBaoCao, never()).xuat(any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyInt());
    }

    private static RequestPostProcessor adminAuth() {
        return authentication(adminAuthentication());
    }

    private static Authentication adminAuthentication() {
        var tk = new TaiKhoan();
        tk.setId(1L);
        tk.setEmail("admin@example.com");
        tk.setHoTen("Admin");
        tk.setSoDienThoai("0900000000");
        tk.setMatKhauHash("hash");
        tk.setVaiTro(VaiTro.ADMIN);
        tk.setTrangThai(TrangThaiTaiKhoan.HOAT_DONG);
        tk.setDaKichHoat(true);
        var principal = new TaiKhoanPrincipal(tk);
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }
}
