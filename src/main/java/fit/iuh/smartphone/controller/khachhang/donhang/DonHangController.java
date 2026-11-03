package fit.iuh.smartphone.controller.khachhang.donhang;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.controller.chung.IpUtils;
import fit.iuh.smartphone.dto.khachhang.danhgia.DanhGiaForm;
import fit.iuh.smartphone.dto.khachhang.danhgia.DongDanhGiaView;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.danhgia.DanhGiaService;
import fit.iuh.smartphone.service.khachhang.donhang.LichSuDonHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Tab "Lich su don hang" trong khu tai khoan (dac ta 2.3.3 + 2.3.4 danh gia). */
@Controller
@RequestMapping("/tai-khoan/don-hang")
@RequiredArgsConstructor
public class DonHangController {

    private final LichSuDonHangService lichSuDonHangService;
    private final DanhGiaService danhGiaService;
    private final HoSoService hoSoService;
    private final DanhGiaProperties danhGiaProperties;
    private final DoiTraProperties doiTraProperties;

    @GetMapping
    public String danhSach(@AuthenticationPrincipal TaiKhoanPrincipal user,
                           @RequestParam(required = false) String trangThai,
                           @RequestParam(defaultValue = "0") int trang, Model model) {
        // Theo doi yeu cau doi / tra nam o tab rieng /tai-khoan/doi-tra, o day chi loc theo trang thai don
        var loc = Arrays.stream(TrangThaiDonHang.values()).filter(t -> t.name().equals(trangThai)).findFirst().orElse(null);
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("trangDon", lichSuDonHangService.danhSach(user.getId(), loc, trang));
        model.addAttribute("demTheoTrangThai", lichSuDonHangService.demTheoTrangThai(user.getId()));
        model.addAttribute("loc", loc);
        model.addAttribute("soNgayDoiTra", doiTraProperties.getSoNgayDoiTra());
        model.addAttribute("cacTrangThai", TrangThaiDonHang.values());
        model.addAttribute("lyDoHuy", LichSuDonHangService.LY_DO_HUY);
        return "account/orders";
    }

    @GetMapping("/{ma}")
    public String chiTiet(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("ct", lichSuDonHangService.chiTiet(ma, user.getId()));
        model.addAttribute("lyDoHuy", LichSuDonHangService.LY_DO_HUY);
        model.addAttribute("soNgayDoiTra", doiTraProperties.getSoNgayDoiTra());
        return "account/order-detail";
    }

    @PostMapping("/{ma}/huy")
    public String huyDon(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma,
                         @RequestParam(defaultValue = "") String lyDo, @RequestParam(defaultValue = "") String lyDoKhac,
                         @RequestParam(defaultValue = "false") boolean tuDanhSach,
                         HttpServletRequest request, RedirectAttributes ra) {
        // Huy tu trang danh sach -> quay ve danh sach; tu trang chi tiet -> ve chi tiet
        var quayVe = tuDanhSach ? "redirect:/tai-khoan/don-hang" : "redirect:/tai-khoan/don-hang/" + ma;
        var chon = lyDo.trim();
        var khac = lyDoKhac.trim();
        if (!LichSuDonHangService.LY_DO_HUY.contains(chon)) {
            ra.addFlashAttribute("error", "Vui lòng chọn lý do hủy đơn");
            return quayVe;
        }
        if (chon.equals("Khác") && (khac.isEmpty() || khac.length() > 400)) {
            ra.addFlashAttribute("error", "Vui lòng ghi rõ lý do hủy (tối đa 400 ký tự)");
            return quayVe;
        }
        var don = lichSuDonHangService.huyDon(ma, user.getId(), chon.equals("Khác") ? "Khác: " + khac : chon,
                IpUtils.ipKhach(request));
        ra.addFlashAttribute("message", "Đã hủy đơn hàng #" + ma
                + (don.getTongTienHoan().signum() > 0 ? ". Tiền đã thanh toán sẽ được hoàn về tài khoản của bạn." : ""));
        return quayVe;
    }

    // ---------- Danh gia san pham (dac ta 2.3.4) ----------

    @GetMapping("/{ma}/danh-gia")
    public String trangDanhGia(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma, Model model) {
        var don = danhGiaService.layDonDaGiao(ma, user.getId());
        var dongs = danhGiaService.layDong(don);
        if (dongs.stream().allMatch(DongDanhGiaView::daDanhGia)) {
            return "redirect:/tai-khoan/don-hang/" + ma + "/danh-gia/da-gui";
        }
        var form = new DanhGiaForm();
        for (var v : dongs) {
            if (!v.daDanhGia()) {
                var d = new DanhGiaForm.Dong();
                d.setChiTietId(v.chiTiet().getId());
                form.getDongs().add(d);
            }
        }
        return hienFormDanhGia(user, don, dongs, form, model);
    }

    @PostMapping("/{ma}/danh-gia")
    public String guiDanhGia(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma,
                             @ModelAttribute("form") DanhGiaForm form, BindingResult br,
                             Model model, RedirectAttributes ra) {
        var don = danhGiaService.layDonDaGiao(ma, user.getId());
        var dongs = danhGiaService.layDong(don);
        if (dongs.stream().allMatch(DongDanhGiaView::daDanhGia)) {
            ra.addFlashAttribute("error", "Bạn đã đánh giá tất cả sản phẩm trong đơn này");
            return "redirect:/tai-khoan/don-hang/" + ma + "/danh-gia/da-gui";
        }
        var dongMap = dongs.stream().collect(Collectors.toMap(v -> v.chiTiet().getId(), Function.identity()));
        if (!danhGiaService.kiemTra(form, dongMap, br)) {
            return hienFormDanhGia(user, don, dongs, form, model);
        }
        try {
            ra.addFlashAttribute("vuaGui", danhGiaService.guiDanhGia(ma, user.getId(), form));
            return "redirect:/tai-khoan/don-hang/" + ma + "/danh-gia/thanh-cong";
        } catch (DataIntegrityViolationException e) {
            // Gui trung (vd 2 tab): UNIQUE chi_tiet_don_hang_id chan, tep vua ghi da duoc xoa khi rollback
            ra.addFlashAttribute("error", "Sản phẩm này đã được đánh giá trước đó");
            return "redirect:/tai-khoan/don-hang/" + ma + "/danh-gia/da-gui";
        }
    }

    @GetMapping("/{ma}/danh-gia/thanh-cong")
    public String danhGiaThanhCong(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma, Model model) {
        // id danh gia vua gui (flash attribute tu POST); khong co = F5 / vao thang URL
        if (!(model.getAttribute("vuaGui") instanceof List<?> ds) || ds.isEmpty()) {
            return "redirect:/tai-khoan/don-hang/" + ma + "/danh-gia/da-gui"; // F5 lai trang cam on
        }
        var don = danhGiaService.layDonDaGiao(ma, user.getId());
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("don", don);
        var vuaGui = ds.stream().map(o -> ((Number) o).longValue()).toList();
        model.addAttribute("dongs", danhGiaService.layVuaGui(don, vuaGui));
        return "account/review-success";
    }

    @GetMapping("/{ma}/danh-gia/da-gui")
    public String danhGiaDaGui(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma, Model model) {
        var don = danhGiaService.layDonDaGiao(ma, user.getId());
        var dongs = danhGiaService.layDong(don);
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("don", don);
        model.addAttribute("dongs", dongs);
        model.addAttribute("soDaGui", dongs.stream().filter(DongDanhGiaView::daDanhGia).count());
        return "account/reviews";
    }

    /** Don khong ton tai / khong phai cua khach / sai trang thai -> ve danh sach kem thong bao. */
    @ExceptionHandler(NghiepVuException.class)
    public String loiNghiepVu(NghiepVuException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", e.getMessage());
        return "redirect:/tai-khoan/don-hang";
    }

    private String hienFormDanhGia(TaiKhoanPrincipal user, DonHang don,
                                   List<DongDanhGiaView> dongs, DanhGiaForm form, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("don", don);
        model.addAttribute("dongMap", dongs.stream().collect(Collectors.toMap(v -> v.chiTiet().getId(), Function.identity())));
        model.addAttribute("daDanhGia", dongs.stream().filter(DongDanhGiaView::daDanhGia).toList());
        model.addAttribute("tongSanPham", dongs.size());
        model.addAttribute("form", form);
        model.addAttribute("gioiHan", danhGiaProperties);
        return "account/review-form";
    }
}
