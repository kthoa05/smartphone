package fit.iuh.smartphone.controller.quantri.kinhdoanh;

import fit.iuh.smartphone.entity.khuyenmai.LoaiGiam;
import fit.iuh.smartphone.entity.khuyenmai.TrangThaiKhuyenMai;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.repository.danhgia.DanhGiaRepository;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.khuyenmai.KhuyenMaiRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.taikhoan.HangThanhVienRepository;
import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.quantri.kinhdoanh.AdminBusinessService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminBusinessController {
    private final AdminBusinessService service;
    private final KhuyenMaiRepository kmRepo;
    private final HangThanhVienRepository hangRepo;
    private final TaiKhoanRepository tkRepo;
    private final KhachHangRepository khRepo;
    private final DiaChiGiaoHangRepository diaChiRepo;
    private final DanhGiaRepository dgRepo;
    private final DonHangRepository donRepo;
    private final SanPhamRepository spRepo;

    private String execute(String url,RedirectAttributes ra,Runnable action){
        try{action.run();ra.addFlashAttribute("success","Thao tác thành công.");}
        catch(NghiepVuException|DataIntegrityViolationException e){ra.addFlashAttribute("error",e instanceof NghiepVuException?e.getMessage():"Dữ liệu không thể lưu vì trùng hoặc đang được sử dụng.");}
        return "redirect:"+url;
    }
    @GetMapping("/khuyen-mai")
    public String khuyenMai(@RequestParam(defaultValue="")String q,@RequestParam(required=false)TrangThaiKhuyenMai trangThai,Model model){
        var list=kmRepo.findAll(Sort.by(Sort.Direction.DESC,"id")).stream()
          .filter(x->q.isBlank()||x.getMaKhuyenMai().toLowerCase().contains(q.toLowerCase())||x.getTenKhuyenMai().toLowerCase().contains(q.toLowerCase()))
          .filter(x->trangThai==null||x.getTrangThai()==trangThai).toList();
        model.addAttribute("vouchers",list);model.addAttribute("q",q);model.addAttribute("trangThai",trangThai);
        model.addAttribute("hangs",hangRepo.findAllByOrderByThuTuAsc());model.addAttribute("sanPhams",spRepo.findAll(Sort.by("tenSanPham")));
        model.addAttribute("loais",LoaiGiam.values());model.addAttribute("trangThais",TrangThaiKhuyenMai.values());
        return "admin/promotions";
    }
    @PostMapping("/khuyen-mai/luu")
    public String luuKhuyenMai(@RequestParam(required=false)Long id,@RequestParam String maKhuyenMai,@RequestParam String tenKhuyenMai,
        @RequestParam(required=false)String moTa,@RequestParam LoaiGiam loaiGiam,@RequestParam BigDecimal giaTriGiam,
        @RequestParam(required=false)BigDecimal giamToiDa,@RequestParam BigDecimal donToiThieu,@RequestParam Integer soLuotToiDa,
        @RequestParam Integer soLuotMoiKhach,@RequestParam(required=false)Integer hangToiThieuId,
        @RequestParam(defaultValue="false")boolean chiChoSinhVien,@RequestParam(defaultValue="false")boolean chiDonDauTien,
        @RequestParam TrangThaiKhuyenMai trangThai,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime ngayBatDau,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime ngayKetThuc,
        @RequestParam(required=false)List<Long> sanPhamIds,RedirectAttributes ra){
        return execute("/admin/khuyen-mai",ra,()->service.luuKhuyenMai(id,maKhuyenMai,tenKhuyenMai,moTa,loaiGiam,giaTriGiam,giamToiDa,donToiThieu,soLuotToiDa,soLuotMoiKhach,hangToiThieuId,chiChoSinhVien,chiDonDauTien,trangThai,ngayBatDau,ngayKetThuc,sanPhamIds));
    }
    @PostMapping("/khuyen-mai/{id}/xoa")
    public String xoaKhuyenMai(@PathVariable Long id,RedirectAttributes ra){return execute("/admin/khuyen-mai",ra,()->service.xoaKhuyenMai(id));}
    @GetMapping("/hang-thanh-vien")
    public String hang(Model m){
        var list=hangRepo.findAllByOrderByThuTuAsc();
        m.addAttribute("hangs",list);
        var max=list.stream().max(java.util.Comparator.comparingInt(HangThanhVien::getThuTu));
        m.addAttribute("nextTierOrder",max.map(h->h.getThuTu()+1).orElse(1));
        m.addAttribute("maxTierThreshold",max.map(HangThanhVien::getTongTienToiThieu).orElse(BigDecimal.ZERO));
        m.addAttribute("suggestedThreshold",max.map(h->h.getTongTienToiThieu().add(BigDecimal.ONE)).orElse(BigDecimal.ZERO));
        m.addAttribute("highestTierName",max.map(HangThanhVien::getTenHang).orElse("Chưa có"));
        return "admin/tiers";
    }
    @PostMapping("/hang-thanh-vien/luu")
    public String luuHang(@RequestParam(required=false)Integer id,@RequestParam String maHang,@RequestParam String tenHang,
        @RequestParam Integer thuTu,@RequestParam BigDecimal tongTienToiThieu,@RequestParam(required=false)String moTaQuyenLoi,RedirectAttributes ra){
        return execute("/admin/hang-thanh-vien",ra,()->service.luuHang(id,maHang,tenHang,thuTu,tongTienToiThieu,moTaQuyenLoi));
    }
    @PostMapping("/hang-thanh-vien/{id}/xoa")
    public String xoaHang(@PathVariable Integer id,RedirectAttributes ra){return execute("/admin/hang-thanh-vien",ra,()->service.xoaHang(id));}
    @GetMapping({"/tai-khoan","/khach-hang"})
    public String taiKhoan(@RequestParam(defaultValue="")String q,@RequestParam(required=false)VaiTro vaiTro,
        @RequestParam(required=false)TrangThaiTaiKhoan trangThai,Model m){
        var ds=tkRepo.findAll(Sort.by(Sort.Direction.DESC,"id")).stream()
          .filter(x->q.isBlank()||x.getEmail().toLowerCase().contains(q.toLowerCase())||x.getHoTen().toLowerCase().contains(q.toLowerCase())||x.getSoDienThoai().contains(q))
          .filter(x->vaiTro==null||x.getVaiTro()==vaiTro).filter(x->trangThai==null||x.getTrangThai()==trangThai).toList();
        m.addAttribute("users",ds);m.addAttribute("khachHangMap",khRepo.findAll().stream().collect(java.util.stream.Collectors.toMap(KhachHang::getTaiKhoanId, x->x)));
        m.addAttribute("hangs",hangRepo.findAllByOrderByThuTuAsc());m.addAttribute("roles",VaiTro.values());m.addAttribute("states",TrangThaiTaiKhoan.values());
        m.addAttribute("q",q);m.addAttribute("vaiTro",vaiTro);m.addAttribute("trangThai",trangThai);return "admin/accounts";
    }
    @PostMapping("/tai-khoan/tao")
    public String taoTk(@RequestParam String email,@RequestParam String soDienThoai,@RequestParam String hoTen,
         @RequestParam String matKhau,@RequestParam VaiTro vaiTro,RedirectAttributes ra){
        return execute("/admin/tai-khoan",ra,()->service.taoTaiKhoan(email,soDienThoai,hoTen,matKhau,vaiTro));
    }
    @PostMapping("/tai-khoan/{id}/sua")
    public String suaTk(@PathVariable Long id,@RequestParam String hoTen,@RequestParam String soDienThoai,
        RedirectAttributes ra){
        return execute("/admin/tai-khoan",ra,()->service.suaTaiKhoan(id,hoTen,soDienThoai));
    }
    @GetMapping("/tai-khoan/{id}")
    public String chiTietTaiKhoan(@PathVariable Long id,Model model){
        var khach=khRepo.findById(id).orElseThrow(()->new NghiepVuException("Không tìm thấy khách hàng."));
        model.addAttribute("khach",khach);
        model.addAttribute("diaChis",diaChiRepo.findByKhachHangIdOrderByLaMacDinhDescIdAsc(id));
        model.addAttribute("donHangs",donRepo.findAllByKhachHangTaiKhoanIdOrderByNgayLapDesc(id));
        return "admin/account-detail";
    }
    @PostMapping("/tai-khoan/{id}/khoa")
    public String khoaTk(@PathVariable Long id,@RequestParam boolean khoa,@RequestParam(defaultValue="")String lyDo,
        @AuthenticationPrincipal TaiKhoanPrincipal principal,RedirectAttributes ra){
        return execute("/admin/tai-khoan",ra,()->service.khoaTaiKhoan(id,principal.getId(),khoa,lyDo));
    }
    @PostMapping("/tai-khoan/{id}/mat-khau")
    public String pass(@PathVariable Long id,@RequestParam String matKhau,RedirectAttributes ra){return execute("/admin/tai-khoan",ra,()->service.datLaiMatKhau(id,matKhau));}
    @GetMapping("/danh-gia")
    public String danhGia(@RequestParam(defaultValue="")String q,@RequestParam(required=false)Boolean hienThi,
        @RequestParam(required=false)Integer sao,Model m){
        var ds=dgRepo.findAll(Sort.by(Sort.Direction.DESC,"id")).stream()
          .filter(d->hienThi==null||d.isHienThi()==hienThi)
          .filter(d->sao==null||d.getSoSao()==sao)
          .filter(d->q.isBlank()||d.getBinhLuan()!=null&&d.getBinhLuan().toLowerCase().contains(q.toLowerCase())).toList();
        m.addAttribute("reviews",ds);m.addAttribute("q",q);m.addAttribute("hienThi",hienThi);m.addAttribute("sao",sao);
        var sp=spRepo.findAll().stream().collect(java.util.stream.Collectors.toMap(SanPham::getId,SanPham::getTenSanPham));
        m.addAttribute("tenSanPham",sp);return "admin/reviews";
    }
    @PostMapping("/danh-gia/{id}/duyet")
    public String duyet(@PathVariable Long id,@RequestParam boolean hienThi,@RequestParam(defaultValue="")String lyDo,
        @AuthenticationPrincipal TaiKhoanPrincipal principal,RedirectAttributes ra){
        return execute("/admin/danh-gia",ra,()->service.duyetDanhGia(id,hienThi,lyDo,principal.getId()));
    }
}
