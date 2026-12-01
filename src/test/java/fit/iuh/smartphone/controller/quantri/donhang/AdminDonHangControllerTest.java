package fit.iuh.smartphone.controller.quantri.donhang;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.PhuongThucThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.dto.quantri.donhang.AdminDonHangChiTietView;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import fit.iuh.smartphone.service.quantri.donhang.AdminOrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AdminDonHangController.class)
@Import(SecurityConfig.class)
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class AdminDonHangControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean AdminOrderService adminOrderService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    @Test
    @DisplayName("GET /admin/don-hang -> danh sach don hang + bo loc")
    void danhSach() throws Exception {
        when(adminOrderService.locDon(any(), anyInt(), anyString(), any(), any())).thenReturn(new PageImpl<>(java.util.List.of()));

        mvc.perform(get("/admin/don-hang").with(adminAuth())
                        .param("trangThai", TrangThaiDonHang.CHO_XAC_NHAN.name())
                        .param("trang", "1")
                        .param("q", "DH")
                        .param("tu", "2026-11-01")
                        .param("den", "2026-11-30"))
                .andExpect(view().name("admin/orders"))
                .andExpect(model().attributeExists("trangDon", "q", "tu", "den", "trangThaiDangChon", "tatCaTrangThai"));
    }

    @Test
    @DisplayName("GET /admin/don-hang/{maDonHang} -> chi tiet don")
    void chiTiet() throws Exception {
        var taiKhoan = new TaiKhoan();
        taiKhoan.setHoTen("Khach Test");
        taiKhoan.setEmail("khach@example.com");
        var khach = new KhachHang();
        khach.setTaiKhoan(taiKhoan);

        var don = new fit.iuh.smartphone.entity.donhang.DonHang();
        don.setMaDonHang("DH001");
        don.setNgayLap(LocalDateTime.now());
        don.setTrangThai(TrangThaiDonHang.CHO_XAC_NHAN);
        don.setTongTienHang(BigDecimal.valueOf(1000000));
        don.setTienGiam(BigDecimal.ZERO);
        don.setPhiVanChuyen(BigDecimal.ZERO);
        don.setTongThanhToan(BigDecimal.valueOf(1000000));
        don.setTienAtPay(BigDecimal.ZERO);
        don.setTongTienHoan(BigDecimal.ZERO);
        don.setKhachHang(khach);
        don.setTenNguoiNhan("Nguyen Van A");
        don.setSoDienThoaiNhan("0900000000");
        don.setDiaChiGiao("1 Le Loi");
        don.setPhuongThucThanhToan(PhuongThucThanhToan.COD);
        don.setTrangThaiThanhToan(TrangThaiThanhToan.CHUA_THANH_TOAN);

        when(adminOrderService.chiTietDon("DH001")).thenReturn(new AdminDonHangChiTietView(
                don, List.of(), Map.of(), List.of(), null, Map.of()));

        mvc.perform(get("/admin/don-hang/DH001").with(adminAuth()))
                .andExpect(view().name("admin/order-detail"))
                .andExpect(model().attributeExists("v", "tatCaTrangThai"));
    }

    @Test
    @DisplayName("POST /admin/don-hang/{maDonHang}/trang-thai -> thanh cong")
    void doiTrangThaiThanhCong() throws Exception {
        mvc.perform(post("/admin/don-hang/DH001/trang-thai")
                        .with(csrf())
                        .with(adminAuth())
                        .param("trangThai", TrangThaiDonHang.DA_XAC_NHAN.name())
                        .param("ghiChu", "xac nhan"))
                .andExpect(redirectedUrl("/admin/don-hang/DH001"))
                .andExpect(flash().attributeExists("success"));

        verify(adminOrderService).doiTrangThaiDon("DH001", TrangThaiDonHang.DA_XAC_NHAN, 1L, "xac nhan");
    }

    @Test
    @DisplayName("POST /admin/don-hang/{maDonHang}/trang-thai -> loi nghiep vu")
    void doiTrangThaiThatBai() throws Exception {
        doThrow(new NghiepVuException("Khong hop le"))
                .when(adminOrderService).doiTrangThaiDon(anyString(), any(), any(), any());

        mvc.perform(post("/admin/don-hang/DH001/trang-thai")
                        .with(csrf())
                        .with(adminAuth())
                        .param("trangThai", TrangThaiDonHang.DA_HUY.name()))
                .andExpect(redirectedUrl("/admin/don-hang/DH001"))
                .andExpect(flash().attribute("error", "Khong hop le"));
    }

    @Test
    @DisplayName("POST /admin/don-hang/{maDonHang}/trang-thai thieu csrf -> 403")
    void doiTrangThaiThieuCsrf() throws Exception {
        mvc.perform(post("/admin/don-hang/DH001/trang-thai")
                        .with(adminAuth())
                        .param("trangThai", TrangThaiDonHang.DA_XAC_NHAN.name()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Customer vao /admin/don-hang -> 403")
    void customerKhongDuocXem() throws Exception {
        mvc.perform(get("/admin/don-hang").with(user("c").roles("CUSTOMER"))).andExpect(status().isForbidden());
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
