package fit.iuh.smartphone.controller.khachhang.doitra;

import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.dto.khachhang.doitra.DoiTraForm;
import fit.iuh.smartphone.dto.khachhang.doitra.DoiTraFormView;
import fit.iuh.smartphone.entity.doitra.LoaiYeuCau;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.doitra.DoiTraService;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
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

/**
 * Yêu cầu đổi / trả hàng của khách (đặc tả 2.3.5).
 * Gửi từ đơn: /tai-khoan/don-hang/{ma}/doi-tra ; theo dõi: /tai-khoan/doi-tra/**.
 */
@Controller
@RequestMapping("/tai-khoan")
@RequiredArgsConstructor
public class DoiTraController {

    private final DoiTraService doiTraService;
    private final HoSoService hoSoService;
    private final DoiTraProperties props;

    @GetMapping("/don-hang/{ma}/doi-tra")
    public String trangGui(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma,
                           @RequestParam(defaultValue = "DOI") LoaiYeuCau loai,
                           @RequestParam(required = false) Long ct, Model model) {
        var view = doiTraService.layFormView(ma, user.getId());
        if (!view.coDongYeuCauDuoc()) {
            throw new NghiepVuException("Tất cả sản phẩm trong đơn đã có yêu cầu đổi / trả");
        }
        var form = new DoiTraForm();
        form.setLoai(loai);
        // Chọn sẵn dòng được truyền vào, không thì dòng đầu tiên còn yêu cầu được
        form.setChiTietId(view.chiTiets().stream()
                .filter(c -> view.conLai().get(c.getId()) > 0 && (ct == null || c.getId().equals(ct)))
                .map(c -> c.getId()).findFirst()
                .orElseGet(() -> view.chiTiets().stream().filter(c -> view.conLai().get(c.getId()) > 0)
                        .map(c -> c.getId()).findFirst().orElse(null)));
        if (loai == LoaiYeuCau.DOI && form.getChiTietId() != null) {
            // Mặc định đổi sang đúng phiên bản đang có (1 đổi 1) nếu còn hàng
            var pbCu = view.chiTiets().stream().filter(c -> c.getId().equals(form.getChiTietId())).findFirst()
                    .map(c -> c.getPhienBan().getId()).orElse(null);
            view.phienBanDoi().get(form.getChiTietId()).stream().filter(pb -> pb.getId().equals(pbCu)).findFirst()
                    .ifPresent(pb -> form.setPhienBanMoiId(pb.getId()));
        }
        return hienForm(user, view, form, model);
    }

    @PostMapping("/don-hang/{ma}/doi-tra")
    public String gui(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma,
                      @ModelAttribute("form") DoiTraForm form, BindingResult br, Model model, RedirectAttributes ra) {
        var view = doiTraService.layFormView(ma, user.getId());
        if (!doiTraService.kiemTra(form, view, br)) {
            return hienForm(user, view, form, model);
        }
        var yc = doiTraService.guiYeuCau(ma, user.getId(), form);
        ra.addFlashAttribute("vuaGui", true);
        return "redirect:/tai-khoan/doi-tra/" + yc.getMaYeuCau() + "/thanh-cong";
    }

    @GetMapping("/doi-tra")
    public String danhSach(@AuthenticationPrincipal TaiKhoanPrincipal user,
                           @RequestParam(defaultValue = "0") int trang, Model model) {
        var page = doiTraService.danhSach(user.getId(), trang);
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("trangYeuCau", page);
        model.addAttribute("anh", doiTraService.anhTheoYeuCau(page.getContent()));
        return "account/returns";
    }

    @GetMapping("/doi-tra/{maYeuCau}")
    public String chiTiet(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String maYeuCau, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("v", doiTraService.chiTiet(maYeuCau, user.getId()));
        return "account/return-detail";
    }

    @GetMapping("/doi-tra/{maYeuCau}/thanh-cong")
    public String thanhCong(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String maYeuCau, Model model) {
        if (model.getAttribute("vuaGui") == null) {
            return "redirect:/tai-khoan/doi-tra/" + maYeuCau; // F5 / vào thẳng URL
        }
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("v", doiTraService.chiTiet(maYeuCau, user.getId()));
        model.addAttribute("email", user.getEmail());
        return "account/return-success";
    }

    /** Đơn / yêu cầu không hợp lệ (quá hạn, chưa giao, không phải của khách...) -> về lịch sử đơn kèm thông báo. */
    @ExceptionHandler(NghiepVuException.class)
    public String loiNghiepVu(NghiepVuException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", e.getMessage());
        return "redirect:/tai-khoan/don-hang";
    }

    private String hienForm(TaiKhoanPrincipal user, DoiTraFormView view, DoiTraForm form, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("view", view);
        model.addAttribute("form", form);
        model.addAttribute("lyDos", form.getLoai() == null ? DoiTraService.LY_DO_DOI : DoiTraService.lyDo(form.getLoai()));
        model.addAttribute("gioiHan", props);
        return "account/return-form";
    }
}
