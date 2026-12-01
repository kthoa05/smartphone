package fit.iuh.smartphone.controller.quantri.doitra;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.entity.doitra.TrangThaiYeuCau;
import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.doitra.LoaiYeuCau;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.dto.quantri.doitra.AdminYeuCauChiTietView;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AdminDoiTraController.class)
@Import(SecurityConfig.class)
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class AdminDoiTraControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean AdminOrderService adminOrderService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    @Test
    @DisplayName("GET /admin/doi-tra -> danh sach yeu cau")
    void danhSach() throws Exception {
        when(adminOrderService.danhSachYeuCau(any(), anyInt())).thenReturn(new PageImpl<>(List.of()));

        mvc.perform(get("/admin/doi-tra").with(adminAuth()).param("trangThai", TrangThaiYeuCau.CHO_DUYET.name()))
                .andExpect(view().name("admin/returns"))
                .andExpect(model().attributeExists("trangYeuCau", "trangThaiDangChon", "tatCaTrangThai"));
    }

    @Test
    @DisplayName("GET /admin/doi-tra/{maYeuCau} -> chi tiet yeu cau")
    void chiTiet() throws Exception {
        var don = new DonHang();
        don.setMaDonHang("DH001");
        var ct = new ChiTietDonHang();
        ct.setDonHang(don);
        ct.setTenSanPham("iPhone");
        var yc = new YeuCauDoiTra();
        yc.setMaYeuCau("YC01");
        yc.setChiTietDonHang(ct);
        yc.setLoai(LoaiYeuCau.DOI);
        yc.setTrangThai(TrangThaiYeuCau.CHO_DUYET);
        yc.setNgayGui(LocalDateTime.now());
        yc.setSoLuong(1);
        yc.setLyDo("Loi man hinh");

        when(adminOrderService.chiTietYeuCau("YC01")).thenReturn(new AdminYeuCauChiTietView(
                yc, List.of(), null, BigDecimal.ZERO));

        mvc.perform(get("/admin/doi-tra/YC01").with(adminAuth()))
                .andExpect(view().name("admin/return-detail"))
                .andExpect(model().attributeExists("v"));
    }

    @Test
    @DisplayName("POST /admin/doi-tra/{maYeuCau}/duyet -> thanh cong")
    void duyetThanhCong() throws Exception {
        mvc.perform(post("/admin/doi-tra/YC01/duyet").with(adminAuth()).with(csrf()).param("ghiChu", "ok"))
                .andExpect(redirectedUrl("/admin/doi-tra/YC01"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST /admin/doi-tra/{maYeuCau}/tu-choi -> thanh cong")
    void tuChoiThanhCong() throws Exception {
        mvc.perform(post("/admin/doi-tra/YC01/tu-choi").with(adminAuth()).with(csrf()).param("lyDo", "khong dat"))
                .andExpect(redirectedUrl("/admin/doi-tra/YC01"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST /admin/doi-tra/{maYeuCau}/nhan-lai -> thanh cong")
    void nhanLaiThanhCong() throws Exception {
        mvc.perform(post("/admin/doi-tra/YC01/nhan-lai").with(adminAuth()).with(csrf()).param("ghiChu", "da nhan"))
                .andExpect(redirectedUrl("/admin/doi-tra/YC01"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST /admin/doi-tra/{maYeuCau}/hoan-tat -> thanh cong")
    void hoanTatThanhCong() throws Exception {
        mvc.perform(post("/admin/doi-tra/YC01/hoan-tat").with(adminAuth()).with(csrf()).param("ghiChu", "done"))
                .andExpect(redirectedUrl("/admin/doi-tra/YC01"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST action doi-tra -> loi nghiep vu")
    void xuLyThatBai() throws Exception {
        doThrow(new NghiepVuException("Yeu cau khong hop le")).when(adminOrderService).hoanTatYeuCau(anyString(), anyLong(), nullable(String.class));

        mvc.perform(post("/admin/doi-tra/YC01/hoan-tat").with(adminAuth()).with(csrf()))
                .andExpect(redirectedUrl("/admin/doi-tra/YC01"))
                .andExpect(flash().attribute("error", "Yeu cau khong hop le"));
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
