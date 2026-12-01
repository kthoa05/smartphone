package fit.iuh.smartphone.controller.quantri.sanpham;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.entity.sanpham.DanhMuc;
import fit.iuh.smartphone.entity.sanpham.PhanLoaiSanPham;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.sanpham.SanPhamNoiDung;
import fit.iuh.smartphone.entity.sanpham.ThuongHieu;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import fit.iuh.smartphone.service.quantri.sanpham.AdminCatalogService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AdminCatalogController.class)
@Import(SecurityConfig.class)
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class AdminCatalogControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean AdminCatalogService service;
    @MockitoBean DanhMucRepository danhMucRepo;
    @MockitoBean ThuongHieuRepository thuongHieuRepo;
    @MockitoBean SanPhamRepository sanPhamRepo;
    @MockitoBean PhienBanSanPhamRepository phienBanRepo;
    @MockitoBean SanPhamNoiDungRepository noiDungRepo;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    @Test
    @DisplayName("GET /admin/danh-muc -> trang categories")
    void danhMuc() throws Exception {
        when(danhMucRepo.findAll(any(Sort.class))).thenReturn(List.of());
        when(thuongHieuRepo.findAllByOrderByTenThuongHieuAsc()).thenReturn(List.of());

        mvc.perform(get("/admin/danh-muc").with(adminAuth()))
                .andExpect(view().name("admin/categories"))
                .andExpect(model().attributeExists("danhMucs", "thuongHieus"));
    }

    @Test
    @DisplayName("POST /admin/danh-muc/luu -> tao moi")
    void luuDanhMuc() throws Exception {
        mvc.perform(post("/admin/danh-muc/luu").with(csrf()).with(adminAuth())
                        .param("tenDanhMuc", "Phone")
                        .param("hienThi", "true"))
                .andExpect(redirectedUrl("/admin/danh-muc"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST /admin/danh-muc/{id}/xoa -> loi")
    void xoaDanhMucLoi() throws Exception {
        doThrow(new NghiepVuException("Dang duoc su dung")).when(service).xoaDanhMuc(1);

        mvc.perform(post("/admin/danh-muc/1/xoa").with(csrf()).with(adminAuth()))
                .andExpect(redirectedUrl("/admin/danh-muc"))
                .andExpect(flash().attribute("error", "Dang duoc su dung"));
    }

    @Test
    @DisplayName("GET /admin/san-pham -> loc danh sach")
    void dsSanPham() throws Exception {
        var dm = new DanhMuc();
        dm.setId(1);
        dm.setTenDanhMuc("Phone");
        var th = new ThuongHieu();
        th.setId(2);
        th.setTenThuongHieu("Apple");
        var sp = new SanPham();
        sp.setId(10L);
        sp.setMaSanPham("SP-0010");
        sp.setTenSanPham("iPhone 16");
        sp.setDanhMuc(dm);
        sp.setThuongHieu(th);
        sp.setTrangThai(TrangThaiSanPham.DANG_BAN);

        when(sanPhamRepo.findAll(any(Sort.class))).thenReturn(List.of(sp));
        when(danhMucRepo.findAll()).thenReturn(List.of(dm));
        when(thuongHieuRepo.findAllByOrderByTenThuongHieuAsc()).thenReturn(List.of(th));

        mvc.perform(get("/admin/san-pham").with(adminAuth())
                        .param("q", "iphone")
                        .param("danhMucId", "1")
                        .param("thuongHieuId", "2")
                        .param("trangThai", TrangThaiSanPham.DANG_BAN.name()))
                .andExpect(view().name("admin/products"))
                .andExpect(model().attributeExists("sanPhams", "danhMucs", "thuongHieus", "trangThais", "phanLoais"));
    }

    @Test
    @DisplayName("GET /admin/san-pham/{id} -> chi tiet")
    void chiTietSanPham() throws Exception {
        var dm = new DanhMuc();
        dm.setId(1);
        var th = new ThuongHieu();
        th.setId(2);
        var sp = new SanPham();
        sp.setId(10L);
        sp.setMaSanPham("SP-0010");
        sp.setTenSanPham("iPhone 16");
        sp.setDanhMuc(dm);
        sp.setThuongHieu(th);
        var nd = new SanPhamNoiDung();
        nd.setSanPhamId(10L);
        nd.setHinhAnh(List.of("https://a.jpg"));
        var pb = new PhienBanSanPham();
        pb.setId(100L);

        when(sanPhamRepo.findById(10L)).thenReturn(Optional.of(sp));
        when(phienBanRepo.findBySanPhamIdOrderByGiaAsc(10L)).thenReturn(List.of(pb));
        when(noiDungRepo.findBySanPhamId(10L)).thenReturn(Optional.of(nd));
        when(danhMucRepo.findAll()).thenReturn(List.of(dm));
        when(thuongHieuRepo.findAllByOrderByTenThuongHieuAsc()).thenReturn(List.of(th));

        mvc.perform(get("/admin/san-pham/10").with(adminAuth()))
                .andExpect(view().name("admin/product-detail"))
                .andExpect(model().attributeExists("sp", "phienBans", "noiDung", "anhUrls"));
    }

    @Test
    @DisplayName("POST /admin/san-pham/luu -> thanh cong redirect chi tiet")
    void luuSanPham() throws Exception {
        when(service.luuSanPham(any(), any(), anyString(), anyInt(), anyInt(), any(), any())).thenReturn(10L);

        mvc.perform(post("/admin/san-pham/luu").with(csrf()).with(adminAuth())
                        .param("tenSanPham", "iPhone 16")
                        .param("thuongHieuId", "2")
                        .param("danhMucId", "1")
                        .param("phanLoai", PhanLoaiSanPham.FLAGSHIP.name())
                        .param("trangThai", TrangThaiSanPham.NHAP.name()))
                .andExpect(redirectedUrl("/admin/san-pham/10"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST /admin/san-pham/luu -> loi nghiep vu")
    void luuSanPhamLoi() throws Exception {
        doThrow(new NghiepVuException("Du lieu khong hop le"))
                .when(service).luuSanPham(any(), any(), anyString(), anyInt(), anyInt(), any(), any());

        mvc.perform(post("/admin/san-pham/luu").with(csrf()).with(adminAuth())
                        .param("id", "10")
                        .param("tenSanPham", "iPhone 16")
                        .param("thuongHieuId", "2")
                        .param("danhMucId", "1")
                        .param("trangThai", TrangThaiSanPham.NHAP.name()))
                .andExpect(redirectedUrl("/admin/san-pham/10"))
                .andExpect(flash().attribute("error", "Du lieu khong hop le"));
    }

    @Test
    @DisplayName("POST /admin/san-pham/{id}/phien-ban/luu -> thanh cong")
    void luuPhienBan() throws Exception {
        mvc.perform(post("/admin/san-pham/10/phien-ban/luu").with(csrf()).with(adminAuth())
                        .param("sku", "IP16-BLK")
                        .param("mauSac", "Black")
                        .param("gia", "20000000")
                        .param("soLuongTon", "8")
                        .param("dangBan", "true"))
                .andExpect(redirectedUrl("/admin/san-pham/10"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST phiên bản giá âm, tồn âm, giá KM >= giá gốc -> @Valid chặn, không gọi service")
    void luuPhienBanSaiDinhDang() throws Exception {
        mvc.perform(post("/admin/san-pham/10/phien-ban/luu").with(csrf()).with(adminAuth())
                        .param("sku", "IP16 BLK!")
                        .param("mauSac", "Black")
                        .param("gia", "20000000")
                        .param("giaGiam", "25000000")
                        .param("soLuongTon", "-1"))
                .andExpect(redirectedUrl("/admin/san-pham/10"))
                .andExpect(flash().attribute("error", containsString("SKU chỉ gồm chữ, số")))
                .andExpect(flash().attribute("error", containsString("Tồn kho không được âm")))
                .andExpect(flash().attribute("error", containsString("Giá khuyến mãi phải thấp hơn giá gốc")));
        verify(service, never())
                .luuPhienBan(any(), anyLong(), any(), any(), any(), any(), any(), any(), any(), anyBoolean());
    }

    @Test
    @DisplayName("POST danh mục tên rỗng -> @Valid chặn, không gọi service")
    void luuDanhMucTenRong() throws Exception {
        mvc.perform(post("/admin/danh-muc/luu").with(csrf()).with(adminAuth()).param("tenDanhMuc", " "))
                .andExpect(redirectedUrl("/admin/danh-muc"))
                .andExpect(flash().attribute("error", "Vui lòng nhập tên danh mục"));
        verify(service, never())
                .luuDanhMuc(any(), any(), any(), any(), anyBoolean());
    }

    @Test
    @DisplayName("POST /admin/san-pham/{id}/noi-dung -> loi, giu gia tri nhap")
    void noiDungLoi() throws Exception {
        doThrow(new DataIntegrityViolationException("db")).when(service).luuNoiDung(anyLong(), any(), anyString());

        mvc.perform(post("/admin/san-pham/10/noi-dung").with(csrf()).with(adminAuth())
                        .param("moTa", "mo ta moi")
                        .param("anhUrls", "https://a.jpg"))
                .andExpect(redirectedUrl("/admin/san-pham/10#content"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("moTa", "mo ta moi"))
                .andExpect(flash().attribute("anhUrls", "https://a.jpg"));
    }

    @Test
    @DisplayName("POST /admin/san-pham/{id}/noi-dung/ajax -> success")
    void noiDungAjaxSuccess() throws Exception {
        mvc.perform(post("/admin/san-pham/10/noi-dung/ajax").with(csrf()).with(adminAuth())
                        .param("moTa", "ok")
                        .param("anhUrls", "https://a.jpg"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("POST /admin/san-pham/{id}/noi-dung/ajax -> bad request nghiep vu")
    void noiDungAjaxBadRequest() throws Exception {
        doThrow(new NghiepVuException("Sai URL")).when(service).luuNoiDung(anyLong(), any(), anyString());

        mvc.perform(post("/admin/san-pham/10/noi-dung/ajax").with(csrf()).with(adminAuth())
                        .param("moTa", "ok")
                        .param("anhUrls", "bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Sai URL"));
    }

    @Test
    @DisplayName("POST /admin/san-pham/{id}/noi-dung/ajax -> 500")
    void noiDungAjaxInternalError() throws Exception {
        doThrow(new RuntimeException("boom")).when(service).luuNoiDung(anyLong(), any(), anyString());

        mvc.perform(post("/admin/san-pham/10/noi-dung/ajax").with(csrf()).with(adminAuth())
                        .param("moTa", "ok"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("POST /admin/san-pham/{id}/anh-upload -> upload nhieu anh")
    void uploadAnh() throws Exception {
        var f = new org.springframework.mock.web.MockMultipartFile("anh", "a.jpg", "image/jpeg", new byte[]{1, 2});

        mvc.perform(multipart("/admin/san-pham/10/anh-upload")
                        .file(f)
                        .with(adminAuth())
                        .with(csrf()))
                .andExpect(redirectedUrl("/admin/san-pham/10#content"));

        verify(service).taiNhieuAnh(anyLong(), any(MultipartFile[].class));
    }

    @Test
    @DisplayName("POST /admin/san-pham/{id}/an -> an san pham")
    void anSanPham() throws Exception {
        mvc.perform(post("/admin/san-pham/10/an").with(csrf()).with(adminAuth()))
                .andExpect(redirectedUrl("/admin/san-pham"))
                .andExpect(flash().attributeExists("success"));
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
