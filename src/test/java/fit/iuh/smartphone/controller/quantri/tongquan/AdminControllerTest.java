package fit.iuh.smartphone.controller.quantri.tongquan;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.sanpham.CatalogService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import fit.iuh.smartphone.service.quantri.baocao.AdminReportService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AdminController.class)
@Import(SecurityConfig.class)
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class AdminControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean CatalogService catalogService;
    @MockitoBean KhachHangRepository khachHangRepository;
    @MockitoBean ThuongHieuRepository thuongHieuRepository;
    @MockitoBean DanhMucRepository danhMucRepository;
    @MockitoBean AdminReportService reports;
    @MockitoBean DonHangRepository donHangRepository;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    @Test
    @DisplayName("GET /admin/dashboard -> tra ve dashboard day du KPI")
    void dashboard() throws Exception {
        var period = new AdminReportService.Period(LocalDate.now().minusDays(29), LocalDate.now(), "NGAY");
        var orderReport = new AdminReportService.OrderReport(
                10, 1, 2, 6, 1,
                new AdminReportService.Series(List.of("01/12/2026"), List.of(10L)),
                List.of("Cho xac nhan"),
                List.of(1L),
                Map.of("Cho xac nhan", 1L)
        );
        var revenueReport = new AdminReportService.RevenueReport(
                BigDecimal.valueOf(1000000), 10,
                new AdminReportService.MoneySeries(List.of("01/12/2026"), List.of(BigDecimal.valueOf(1000000))),
                List.of(10L)
        );

        when(catalogService.demSanPhamDangBan()).thenReturn(30L);
        when(khachHangRepository.count()).thenReturn(100L);
        when(thuongHieuRepository.count()).thenReturn(5L);
        when(danhMucRepository.count()).thenReturn(8L);
        when(reports.period(any(), any(), any())).thenReturn(period);
        when(reports.orders(period)).thenReturn(orderReport);
        when(reports.revenue(period)).thenReturn(revenueReport);
        when(reports.top(period, null, null, 5)).thenReturn(List.of());
        when(donHangRepository.count()).thenReturn(120L);

        mvc.perform(get("/admin/dashboard").with(adminAuth()))
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attributeExists("soSanPhamDangBan", "soKhachHang", "soThuongHieu", "soDanhMuc"))
                .andExpect(model().attributeExists("donHangKpi", "doanhThuKpi", "topSanPham", "tatCaDonHang"));
    }

    @Test
    @DisplayName("GET /admin va /admin/ -> cung tra ve dashboard")
    void adminAlias() throws Exception {
        when(catalogService.demSanPhamDangBan()).thenReturn(0L);
        when(khachHangRepository.count()).thenReturn(0L);
        when(thuongHieuRepository.count()).thenReturn(0L);
        when(danhMucRepository.count()).thenReturn(0L);
        var period = new AdminReportService.Period(LocalDate.now().minusDays(29), LocalDate.now(), "NGAY");
        when(reports.period(any(), any(), any())).thenReturn(period);
        when(reports.orders(period)).thenReturn(new AdminReportService.OrderReport(0, 0, 0, 0, 0,
                new AdminReportService.Series(List.of(), List.of()), List.of(), List.of(), Map.of()));
        when(reports.revenue(period)).thenReturn(new AdminReportService.RevenueReport(BigDecimal.ZERO, 0,
                new AdminReportService.MoneySeries(List.of(), List.of()), List.of()));
        when(reports.top(period, null, null, 5)).thenReturn(List.of());
        when(donHangRepository.count()).thenReturn(0L);

        mvc.perform(get("/admin").with(adminAuth())).andExpect(view().name("admin/dashboard"));
        mvc.perform(get("/admin/").with(adminAuth())).andExpect(view().name("admin/dashboard"));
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
