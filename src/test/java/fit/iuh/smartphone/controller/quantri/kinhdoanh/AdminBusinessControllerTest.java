package fit.iuh.smartphone.controller.quantri.kinhdoanh;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.hamcrest.Matchers.containsString;
import org.springframework.data.domain.PageImpl;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.TaoTaiKhoanForm;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.TaiKhoanAdminView;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.KhuyenMaiForm;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.DanhGiaAdminView;
import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.entity.danhgia.DanhGia;
import fit.iuh.smartphone.entity.khuyenmai.KhuyenMai;
import fit.iuh.smartphone.entity.khuyenmai.LoaiGiam;
import fit.iuh.smartphone.entity.khuyenmai.TrangThaiKhuyenMai;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.security.CustomUserDetailsService;
import fit.iuh.smartphone.security.JwtService;
import fit.iuh.smartphone.security.SecurityConfig;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.CustomerMenuService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import fit.iuh.smartphone.service.quantri.kinhdoanh.AdminBusinessService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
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

@WebMvcTest(AdminBusinessController.class)
@Import(SecurityConfig.class)
@EnableConfigurationProperties({DanhGiaProperties.class, DoiTraProperties.class})
class AdminBusinessControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean AdminBusinessService service;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;
    @MockitoBean GioHangService gioHangService;
    @MockitoBean CustomerMenuService customerMenuService;
    @MockitoBean(name = "troLyService") TroLyService troLyService;

    @Test
    @DisplayName("GET /admin/khuyen-mai -> danh sach khuyen mai")
    void khuyenMai() throws Exception {
        var km = new KhuyenMai();
        km.setId(1L);
        km.setMaKhuyenMai("KM10");
        km.setTenKhuyenMai("Giam 10%");
        km.setLoaiGiam(LoaiGiam.PHAN_TRAM);
        km.setGiaTriGiam(BigDecimal.TEN);
        km.setTrangThai(TrangThaiKhuyenMai.DANG_CHAY);
        when(service.danhSachKhuyenMai("KM", null, 0)).thenReturn(new PageImpl<>(List.of(km)));

        mvc.perform(get("/admin/khuyen-mai").with(adminAuth()).param("q", "KM"))
                .andExpect(view().name("admin/promotions"))
                .andExpect(model().attributeExists("trangVoucher", "q", "hangs", "sanPhams", "loais", "trangThais"));
    }

    @Test
    @DisplayName("POST /admin/khuyen-mai/luu -> thanh cong")
    void luuKhuyenMai() throws Exception {
        mvc.perform(post("/admin/khuyen-mai/luu").with(adminAuth()).with(csrf())
                        .param("maKhuyenMai", "KM10")
                        .param("tenKhuyenMai", "Giam 10%")
                        .param("loaiGiam", LoaiGiam.PHAN_TRAM.name())
                        .param("giaTriGiam", "10")
                        .param("donToiThieu", "0")
                        .param("soLuotToiDa", "100")
                        .param("soLuotMoiKhach", "1")
                        .param("trangThai", TrangThaiKhuyenMai.DANG_CHAY.name())
                        .param("ngayBatDau", "2026-12-01T08:00:00")
                        .param("ngayKetThuc", "2026-12-31T23:00:00"))
                .andExpect(redirectedUrl("/admin/khuyen-mai"))
                .andExpect(flash().attributeExists("success"));
        verify(service).luuKhuyenMai(any(KhuyenMaiForm.class));
    }

    @Test
    @DisplayName("POST /admin/khuyen-mai/luu thiếu mã, giá trị âm -> @Valid chặn, báo lỗi, không gọi service")
    void luuKhuyenMaiSaiDinhDang() throws Exception {
        mvc.perform(post("/admin/khuyen-mai/luu").with(adminAuth()).with(csrf())
                        .param("maKhuyenMai", "")
                        .param("tenKhuyenMai", "Giam")
                        .param("loaiGiam", LoaiGiam.PHAN_TRAM.name())
                        .param("giaTriGiam", "-5")
                        .param("donToiThieu", "0")
                        .param("soLuotToiDa", "0")
                        .param("soLuotMoiKhach", "1")
                        .param("trangThai", TrangThaiKhuyenMai.DANG_CHAY.name())
                        .param("ngayBatDau", "2026-12-01T08:00:00")
                        .param("ngayKetThuc", "2026-12-31T23:00:00"))
                .andExpect(redirectedUrl("/admin/khuyen-mai"))
                .andExpect(flash().attribute("error", containsString("Vui lòng nhập mã khuyến mãi")))
                .andExpect(flash().attribute("error", containsString("Giá trị giảm phải lớn hơn 0")))
                .andExpect(flash().attribute("error", containsString("Tổng số lượt dùng tối thiểu là 1")));
        verify(service, never()).luuKhuyenMai(any(KhuyenMaiForm.class));
    }

    @Test
    @DisplayName("POST /admin/khuyen-mai/luu ngày sai định dạng -> báo lỗi trường, không gọi service")
    void luuKhuyenMaiSaiNgay() throws Exception {
        mvc.perform(post("/admin/khuyen-mai/luu").with(adminAuth()).with(csrf())
                        .param("maKhuyenMai", "KM10")
                        .param("tenKhuyenMai", "Giam 10%")
                        .param("loaiGiam", LoaiGiam.PHAN_TRAM.name())
                        .param("giaTriGiam", "10")
                        .param("donToiThieu", "0")
                        .param("soLuotToiDa", "100")
                        .param("soLuotMoiKhach", "1")
                        .param("trangThai", TrangThaiKhuyenMai.DANG_CHAY.name())
                        .param("ngayBatDau", "khong-phai-ngay")
                        .param("ngayKetThuc", "2026-12-31T23:00:00"))
                .andExpect(redirectedUrl("/admin/khuyen-mai"))
                .andExpect(flash().attribute("error", containsString("ngayBatDau")));
        verify(service, never()).luuKhuyenMai(any(KhuyenMaiForm.class));
    }

    @Test
    @DisplayName("POST /admin/khuyen-mai/{id}/xoa -> loi nghiep vu")
    void xoaKhuyenMaiLoi() throws Exception {
        doThrow(new NghiepVuException("Khuyen mai da ap dung"))
                .when(service).xoaKhuyenMai(anyLong());

        mvc.perform(post("/admin/khuyen-mai/1/xoa").with(adminAuth()).with(csrf()))
                .andExpect(redirectedUrl("/admin/khuyen-mai"))
                .andExpect(flash().attribute("error", "Khuyen mai da ap dung"));
    }

    @Test
    @DisplayName("GET /admin/hang-thanh-vien -> thong tin tiers")
    void hangThanhVien() throws Exception {
        var h = new HangThanhVien();
        h.setId(1);
        h.setMaHang("BAC");
        h.setTenHang("Bac");
        h.setThuTu(2);
        h.setTongTienToiThieu(BigDecimal.valueOf(1000000));
        when(service.dsHang()).thenReturn(List.of(h));

        mvc.perform(get("/admin/hang-thanh-vien").with(adminAuth()))
                .andExpect(view().name("admin/tiers"))
                .andExpect(model().attributeExists("hangs", "nextTierOrder", "maxTierThreshold", "suggestedThreshold", "highestTierName"));
    }

    @Test
    @DisplayName("POST /admin/hang-thanh-vien/luu -> thanh cong")
    void luuHang() throws Exception {
        mvc.perform(post("/admin/hang-thanh-vien/luu").with(adminAuth()).with(csrf())
                        .param("maHang", "KIM_CUONG")
                        .param("tenHang", "Kim Cuong")
                        .param("thuTu", "4")
                        .param("tongTienToiThieu", "5000000"))
                .andExpect(redirectedUrl("/admin/hang-thanh-vien"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("GET /admin/tai-khoan -> danh sach tai khoan")
    void taiKhoan() throws Exception {
        var tk = new TaiKhoan();
        tk.setId(10L);
        tk.setEmail("u@example.com");
        tk.setHoTen("User");
        tk.setSoDienThoai("0911222333");
        tk.setVaiTro(VaiTro.CUSTOMER);
        tk.setTrangThai(TrangThaiTaiKhoan.HOAT_DONG);
        var kh = new KhachHang();
        kh.setTaiKhoanId(10L);
        var hang = new HangThanhVien();
        hang.setTenHang("Bac");
        kh.setHang(hang);

        when(service.danhSachTaiKhoan("u@", null, null, null, 0))
                .thenReturn(new PageImpl<>(List.of(TaiKhoanAdminView.tu(tk, kh))));

        mvc.perform(get("/admin/tai-khoan").with(adminAuth()).param("q", "u@"))
                .andExpect(view().name("admin/accounts"))
                .andExpect(model().attributeExists("trangTaiKhoan", "hangs", "roles", "states"));
    }

    @Test
    @DisplayName("POST /admin/tai-khoan/tao -> thanh cong")
    void taoTaiKhoan() throws Exception {
        mvc.perform(post("/admin/tai-khoan/tao").with(adminAuth()).with(csrf())
                        .param("email", "new@example.com")
                        .param("soDienThoai", "0901234567")
                        .param("hoTen", "New User")
                        .param("matKhau", "Password@123")
                        .param("vaiTro", VaiTro.CUSTOMER.name()))
                .andExpect(redirectedUrl("/admin/tai-khoan"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST /admin/tai-khoan/tao email sai, mật khẩu ngắn -> @Valid chặn, không gọi service")
    void taoTaiKhoanSaiDinhDang() throws Exception {
        mvc.perform(post("/admin/tai-khoan/tao").with(adminAuth()).with(csrf())
                        .param("email", "khong-phai-email")
                        .param("soDienThoai", "0901234567")
                        .param("hoTen", "New User")
                        .param("matKhau", "123")
                        .param("vaiTro", VaiTro.CUSTOMER.name()))
                .andExpect(redirectedUrl("/admin/tai-khoan"))
                .andExpect(flash().attribute("error", containsString("Email không đúng định dạng")))
                .andExpect(flash().attribute("error", containsString("Mật khẩu phải có 8–72 ký tự")));
        verify(service, never()).taoTaiKhoan(any(TaoTaiKhoanForm.class));
    }

    @Test
    @DisplayName("POST /admin/tai-khoan/{id}/sua -> thanh cong")
    void suaTaiKhoan() throws Exception {
        mvc.perform(post("/admin/tai-khoan/10/sua").with(adminAuth()).with(csrf())
                        .param("hoTen", "Updated")
                        .param("soDienThoai", "0909999999")
                        .param("laSinhVien", "true")
                        .param("emailSinhVien", "sv@edu.vn"))
                .andExpect(redirectedUrl("/admin/tai-khoan"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST /admin/tai-khoan/{id}/khoa -> thanh cong")
    void khoaTaiKhoan() throws Exception {
        mvc.perform(post("/admin/tai-khoan/10/khoa").with(adminAuth()).with(csrf())
                        .param("khoa", "true")
                        .param("lyDo", "vi pham"))
                .andExpect(redirectedUrl("/admin/tai-khoan"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST /admin/tai-khoan/{id}/mat-khau -> loi DataIntegrity")
    void datLaiMatKhauLoi() throws Exception {
        doThrow(new DataIntegrityViolationException("dup"))
                .when(service).datLaiMatKhau(anyLong(), anyString());

        mvc.perform(post("/admin/tai-khoan/10/mat-khau").with(adminAuth()).with(csrf())
                        .param("matKhau", "Password@123"))
                .andExpect(redirectedUrl("/admin/tai-khoan"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    @DisplayName("GET /admin/danh-gia -> danh sach review")
    void danhGia() throws Exception {
        var dg = new DanhGia();
        dg.setId(1L);
        dg.setSoSao(5);
        dg.setBinhLuan("rat tot");
        dg.setHienThi(true);
        dg.setSanPhamId(2L);
        var sp = new SanPham();
        sp.setId(2L);
        sp.setTenSanPham("Galaxy S");
        sp.setMaSanPham("GS");
        sp.setNgayTao(LocalDateTime.now());

        when(service.danhSachDanhGia("tot", true, null, null, 0))
                .thenReturn(new PageImpl<>(List.of(DanhGiaAdminView.tu(dg, sp.getTenSanPham()))));
        when(service.dsSanPhamTheoTen()).thenReturn(List.of(sp));

        mvc.perform(get("/admin/danh-gia").with(adminAuth()).param("q", "tot").param("hienThi", "true"))
                .andExpect(view().name("admin/reviews"))
                .andExpect(model().attributeExists("trangDanhGia", "sanPhams", "q", "hienThi"));
    }

    @Test
    @DisplayName("POST /admin/danh-gia/{id}/duyet -> thanh cong")
    void duyetDanhGia() throws Exception {
        mvc.perform(post("/admin/danh-gia/1/duyet").with(adminAuth()).with(csrf())
                        .param("hienThi", "false")
                        .param("lyDo", "spam"))
                .andExpect(redirectedUrl("/admin/danh-gia"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @DisplayName("POST action business -> bat loi nghiep vu")
    void actionBusinessError() throws Exception {
        doThrow(new NghiepVuException("Loi thao tac"))
                .when(service).khoaTaiKhoan(anyLong(), anyLong(), anyBoolean(), anyString());

        mvc.perform(post("/admin/tai-khoan/10/khoa").with(adminAuth()).with(csrf())
                        .param("khoa", "true"))
                .andExpect(redirectedUrl("/admin/tai-khoan"))
                .andExpect(flash().attribute("error", "Loi thao tac"));
    }

    @Test
    @DisplayName("GET /admin/tai-khoan/{id} -> trang chi tiết khách (hồ sơ, địa chỉ, lịch sử đơn)")
    void chiTietTaiKhoan() throws Exception {
        var tk = new TaiKhoan();
        tk.setId(10L);
        tk.setHoTen("Khach");
        tk.setEmail("k@example.com");
        tk.setSoDienThoai("0911222333");
        var hang = new HangThanhVien();
        hang.setTenHang("Bac");
        var kh = new KhachHang();
        kh.setTaiKhoan(tk);
        kh.setTaiKhoanId(10L);
        kh.setHang(hang);
        kh.setTongTien12Thang(BigDecimal.ZERO);
        when(service.chiTietKhachHang(10L)).thenReturn(new AdminBusinessService.ChiTietKhachHang(kh, List.of(), List.of()));

        mvc.perform(get("/admin/tai-khoan/10").with(adminAuth()))
                .andExpect(view().name("admin/account-detail"))
                .andExpect(model().attributeExists("khach", "diaChis", "donHangs"));
    }

    @Test
    @DisplayName("GET /admin/tai-khoan/{id} không phải khách -> về danh sách kèm lỗi")
    void chiTietTaiKhoanKhongTonTai() throws Exception {
        when(service.chiTietKhachHang(999L)).thenThrow(new NghiepVuException("Không tìm thấy khách hàng."));

        mvc.perform(get("/admin/tai-khoan/999").with(adminAuth()))
                .andExpect(redirectedUrl("/admin/tai-khoan"))
                .andExpect(flash().attribute("error", "Không tìm thấy khách hàng."));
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
