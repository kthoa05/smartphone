package fit.iuh.smartphone.controller.quantri.sanpham;

import java.util.stream.Collectors;
import org.springframework.validation.FieldError;
import org.springframework.validation.BindingResult;
import jakarta.validation.Valid;
import fit.iuh.smartphone.dto.quantri.sanpham.PhienBanForm;
import fit.iuh.smartphone.dto.quantri.sanpham.DanhMucForm;
import io.swagger.v3.oas.annotations.Operation;
import fit.iuh.smartphone.entity.sanpham.PhanLoaiSanPham;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.quantri.sanpham.AdminCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.Locale;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminCatalogController {
    private final AdminCatalogService service;
    private final DanhMucRepository danhMucRepo;
    private final ThuongHieuRepository thuongHieuRepo;
    private final SanPhamRepository sanPhamRepo;
    private final PhienBanSanPhamRepository phienBanRepo;
    private final SanPhamNoiDungRepository noiDungRepo;

    private String execute(String redirect,RedirectAttributes ra,Runnable r){return execute(redirect,ra,r,"Đã lưu thay đổi thành công.");}
    private String execute(String redirect,RedirectAttributes ra,Runnable r,String message){
        try{r.run();ra.addFlashAttribute("success",message);}
        catch(NghiepVuException|DataIntegrityViolationException e){ra.addFlashAttribute("error",e instanceof NghiepVuException?e.getMessage():"Dữ liệu đã được tham chiếu hoặc trùng mã.");}
        return "redirect:"+redirect;
    }
    @GetMapping("/danh-muc")
    public String danhMuc(Model m){
        m.addAttribute("danhMucs",danhMucRepo.findAll(Sort.by("id")));
        m.addAttribute("thuongHieus",thuongHieuRepo.findAllByOrderByTenThuongHieuAsc());
        return "admin/categories";
    }
    @PostMapping("/danh-muc/luu")
    public String luuDanhMuc(@Valid @ModelAttribute DanhMucForm f, BindingResult br, RedirectAttributes ra) {
        if (coLoi(br, ra)) {
            return "redirect:/admin/danh-muc";
        }
        return execute("/admin/danh-muc", ra,
                () -> service.luuDanhMuc(f.getId(), f.getTenDanhMuc(), f.getMoTa(), f.getDanhMucChaId(), f.isHienThi()),
                f.getId() == null ? "Đã thêm danh mục thành công." : "Đã cập nhật danh mục thành công.");
    }
    @PostMapping("/danh-muc/{id}/xoa")
    public String xoaDanhMuc(@PathVariable Integer id,RedirectAttributes ra){return execute("/admin/danh-muc",ra,()->service.xoaDanhMuc(id),"Đã xóa danh mục thành công.");}
    @PostMapping("/thuong-hieu/luu")
    public String luuThuongHieu(@RequestParam(required=false)Integer id,@RequestParam String tenThuongHieu,@RequestParam(required=false)String logoUrl,RedirectAttributes ra){
        return execute("/admin/danh-muc",ra,()->service.luuThuongHieu(id,tenThuongHieu,logoUrl),id == null ? "Đã thêm thương hiệu thành công." : "Đã cập nhật thương hiệu thành công.");
    }
    @PostMapping("/thuong-hieu/{id}/xoa")
    public String xoaThuongHieu(@PathVariable Integer id,RedirectAttributes ra){return execute("/admin/danh-muc",ra,()->service.xoaThuongHieu(id),"Đã xóa thương hiệu thành công.");}
    @GetMapping("/san-pham")
    public String dsSanPham(@RequestParam(defaultValue="")String q,@RequestParam(required=false)Integer danhMucId,
        @RequestParam(required=false)Integer thuongHieuId,@RequestParam(required=false)TrangThaiSanPham trangThai,Model model){
        String keyword=q.strip().toLowerCase(Locale.ROOT);
        var ds=sanPhamRepo.findAll(Sort.by(Sort.Direction.DESC,"id")).stream()
            .filter(s->keyword.isEmpty()||s.getTenSanPham().toLowerCase(Locale.ROOT).contains(keyword)||s.getMaSanPham().toLowerCase(Locale.ROOT).contains(keyword))
            .filter(s->danhMucId==null||s.getDanhMuc().getId().equals(danhMucId))
            .filter(s->thuongHieuId==null||s.getThuongHieu().getId().equals(thuongHieuId))
            .filter(s->trangThai==null||s.getTrangThai()==trangThai).toList();
        model.addAttribute("sanPhams",ds);model.addAttribute("q",q);model.addAttribute("danhMucId",danhMucId);
        model.addAttribute("thuongHieuId",thuongHieuId);model.addAttribute("trangThai",trangThai);
        model.addAttribute("danhMucs",danhMucRepo.findAll());model.addAttribute("thuongHieus",thuongHieuRepo.findAllByOrderByTenThuongHieuAsc());
        model.addAttribute("trangThais",TrangThaiSanPham.values());model.addAttribute("phanLoais",PhanLoaiSanPham.values());
        return "admin/products";
    }
    @GetMapping("/san-pham/{id}")
    public String chiTietSanPham(@PathVariable Long id,Model model){
        var sp=sanPhamRepo.findById(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        model.addAttribute("sp",sp);model.addAttribute("phienBans",phienBanRepo.findBySanPhamIdOrderByGiaAsc(id));
        var noiDung = noiDungRepo.findBySanPhamId(id).orElse(null);
        model.addAttribute("noiDung",noiDung);
        // Giữ danh sách URL (lưu trong MongoDB) qua các lần tải lại trang.
        if (!model.containsAttribute("anhUrls")) {
            model.addAttribute("anhUrls",noiDung!=null && noiDung.getHinhAnh()!=null
                ? String.join("\n",noiDung.getHinhAnh()) : "");
        }
        model.addAttribute("danhMucs",danhMucRepo.findAll());model.addAttribute("thuongHieus",thuongHieuRepo.findAllByOrderByTenThuongHieuAsc());
        model.addAttribute("trangThais",TrangThaiSanPham.values());model.addAttribute("phanLoais",PhanLoaiSanPham.values());
        return "admin/product-detail";
    }
    @PostMapping("/san-pham/luu")
    public String luuSanPham(@RequestParam(required=false)Long id,@RequestParam(required=false) String maSanPham,@RequestParam String tenSanPham,
        @RequestParam Integer thuongHieuId,@RequestParam Integer danhMucId,@RequestParam(required=false)PhanLoaiSanPham phanLoai,
        @RequestParam(defaultValue="NHAP")TrangThaiSanPham trangThai,RedirectAttributes ra){
        try {
            Long savedId=service.luuSanPham(id,maSanPham,tenSanPham,thuongHieuId,danhMucId,phanLoai,trangThai);
            ra.addFlashAttribute("success", id==null
                ? "Đã tạo sản phẩm nháp. Hãy thêm phiên bản, giá, ảnh và chọn trạng thái ĐANG_BAN để khách hàng thấy sản phẩm."
                : (trangThai==TrangThaiSanPham.DANG_BAN
                    ? "Đã mở bán sản phẩm. Khách hàng có thể xem ở trang cửa hàng."
                    : "Đã cập nhật sản phẩm."));
            return "redirect:/admin/san-pham/"+savedId;
        } catch (NghiepVuException|DataIntegrityViolationException e) {
            ra.addFlashAttribute("error",e instanceof NghiepVuException?e.getMessage():"Dữ liệu không hợp lệ hoặc trùng mã.");
            return "redirect:"+(id==null?"/admin/san-pham":"/admin/san-pham/"+id);
        }
    }
    @PostMapping("/san-pham/{id}/an")
    public String anSanPham(@PathVariable Long id,RedirectAttributes ra){return execute("/admin/san-pham",ra,()->service.anSanPham(id));}
    @PostMapping("/san-pham/{id}/phien-ban/luu")
    public String luuPhienBan(@PathVariable Long id, @Valid @ModelAttribute PhienBanForm f, BindingResult br,
                              RedirectAttributes ra) {
        if (coLoi(br, ra)) {
            return "redirect:/admin/san-pham/" + id;
        }
        return execute("/admin/san-pham/" + id, ra, () -> service.luuPhienBan(f.getPhienBanId(), id, f.getSku(),
                f.getMauSac(), f.getRam(), f.getDungLuong(), f.getGia(), f.getGiaGiam(), f.getSoLuongTon(), f.isDangBan()));
    }

    /** Form sai dinh dang (@Valid) -> gom thong bao loi vao flash, khong goi service. */
    private static boolean coLoi(BindingResult br, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            return false;
        }
        ra.addFlashAttribute("error", br.getAllErrors().stream()
                .map(e -> e instanceof FieldError fe && fe.isBindingFailure()
                        ? "Giá trị trường " + fe.getField() + " không hợp lệ"
                        : e.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining("; ")));
        return true;
    }
    @PostMapping("/san-pham/{id}/phien-ban/{phienBanId}/xoa")
    public String xoaPhienBan(@PathVariable Long id,@PathVariable Long phienBanId,RedirectAttributes ra){return execute("/admin/san-pham/"+id,ra,()->service.xoaPhienBan(phienBanId));}
    @PostMapping("/san-pham/{id}/noi-dung")
    public String noiDung(@PathVariable Long id,@RequestParam(required=false)String moTa,@RequestParam(defaultValue="")String anhUrls,RedirectAttributes ra){
        try {
            service.luuNoiDung(id,moTa,anhUrls);
            ra.addFlashAttribute("success","Đã lưu nội dung và danh sách ảnh.");
        } catch (NghiepVuException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("error",e instanceof NghiepVuException ? e.getMessage() : "Không thể lưu nội dung sản phẩm.");
            // Khi thất bại: giữ những gì người dùng nhập, không lấy lại giá trị cũ từ DB.
            ra.addFlashAttribute("moTa",moTa);
            ra.addFlashAttribute("anhUrls",anhUrls);
        }
        return "redirect:/admin/san-pham/"+id+"#content";
    }

    /** AJAX: lưu nội dung và chỉ gửi success=true sau khi cả MongoDB và MariaDB lưu xong. */
    @Operation(summary = "[Admin] Lưu mô tả + ảnh sản phẩm (AJAX)",
            description = "200 {success:true} | 400 dữ liệu không hợp lệ | 500 lỗi lưu MongoDB/MariaDB")
    @PostMapping("/san-pham/{id}/noi-dung/ajax")
    @ResponseBody
    public org.springframework.http.ResponseEntity<java.util.Map<String, Object>> noiDungAjax(
            @PathVariable Long id,
            @RequestParam(required=false) String moTa,
            @RequestParam(defaultValue="") String anhUrls) {
        try {
            service.luuNoiDung(id, moTa, anhUrls);
            return org.springframework.http.ResponseEntity.ok(java.util.Map.of(
                "success", true, "message", "Đã lưu thành công. Các ô nhập và ảnh xem trước đã được xóa. Tải lại trang để xem nội dung đã lưu."));
        } catch (NghiepVuException e) {
            return org.springframework.http.ResponseEntity.badRequest().body(java.util.Map.of(
                "success", false, "message", e.getMessage()));
        } catch (DataIntegrityViolationException e) {
            return org.springframework.http.ResponseEntity.badRequest().body(java.util.Map.of(
                "success", false, "message", "Dữ liệu không hợp lệ. Hãy kiểm tra rồi lưu lại."));
        } catch (RuntimeException e) {
            return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR).body(java.util.Map.of(
                "success", false, "message", "Lưu thất bại. Vui lòng kiểm tra kết nối và thử lại."));
        }
    }

    @PostMapping("/san-pham/{id}/anh-upload")
    public String uploadAnh(@PathVariable Long id,@RequestParam("anh") org.springframework.web.multipart.MultipartFile[] anh,RedirectAttributes ra){
        return execute("/admin/san-pham/"+id+"#content",ra,()->service.taiNhieuAnh(id,anh));
    }
}
