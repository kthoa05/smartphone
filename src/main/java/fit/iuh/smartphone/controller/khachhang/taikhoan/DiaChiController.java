package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.controller.chung.IpUtils;
import fit.iuh.smartphone.dto.khachhang.taikhoan.DiaChiForm;
import fit.iuh.smartphone.entity.taikhoan.LoaiDiaChi;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.taikhoan.DiaChiService;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.RequestContextUtils;

/** Tab "Dia chi nhan hang" trong tai khoan (dac ta 2.3.1): xem, them, sua, xoa, dat mac dinh. */
@Controller
@RequestMapping("/tai-khoan/dia-chi")
@RequiredArgsConstructor
public class DiaChiController {

    private static final String VE_DANH_SACH = "redirect:/tai-khoan/dia-chi";

    private final DiaChiService diaChiService;
    private final HoSoService hoSoService;

    @GetMapping
    public String danhSach(@AuthenticationPrincipal TaiKhoanPrincipal user, Model model) {
        var ds = diaChiService.danhSach(user.getId());
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("diaChis", ds);
        model.addAttribute("soDaLuu", ds.size());
        model.addAttribute("soToiDa", DiaChiService.SO_DIA_CHI_TOI_DA);
        return "account/addresses";
    }

    @GetMapping("/them")
    public String formThem(@AuthenticationPrincipal TaiKhoanPrincipal user, Model model, RedirectAttributes ra) {
        if (diaChiService.dem(user.getId()) >= DiaChiService.SO_DIA_CHI_TOI_DA) {
            ra.addFlashAttribute("error", "Bạn đã lưu tối đa " + DiaChiService.SO_DIA_CHI_TOI_DA + " địa chỉ, vui lòng xóa bớt trước khi thêm mới");
            return VE_DANH_SACH;
        }
        return hienForm(user, new DiaChiForm(), null, false, model);
    }

    @PostMapping
    public String them(@AuthenticationPrincipal TaiKhoanPrincipal user, @Valid @ModelAttribute("form") DiaChiForm form,
                       BindingResult br, HttpServletRequest request, Model model) {
        if (br.hasErrors()) {
            return hienForm(user, form, null, false, model);
        }
        try {
            var dc = diaChiService.them(user.getId(), form, IpUtils.ipKhach(request));
            return VE_DANH_SACH + "/" + dc.getId() + "/thanh-cong";
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return hienForm(user, form, null, false, model);
        }
    }

    @GetMapping("/{id}/thanh-cong")
    public String thanhCong(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable Long id, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("dc", diaChiService.lay(id, user.getId()));
        model.addAttribute("soDaLuu", diaChiService.dem(user.getId()));
        model.addAttribute("soToiDa", DiaChiService.SO_DIA_CHI_TOI_DA);
        return "account/address-success";
    }

    @GetMapping("/{id}/sua")
    public String formSua(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable Long id, Model model) {
        return hienForm(user, diaChiService.taoForm(id, user.getId()), id, diaChiService.lay(id, user.getId()).isLaMacDinh(), model);
    }

    @PostMapping("/{id}")
    public String sua(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable Long id,
                      @Valid @ModelAttribute("form") DiaChiForm form, BindingResult br,
                      HttpServletRequest request, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return hienForm(user, form, id, diaChiService.lay(id, user.getId()).isLaMacDinh(), model);
        }
        diaChiService.sua(id, user.getId(), form, IpUtils.ipKhach(request));
        ra.addFlashAttribute("message", "Đã cập nhật địa chỉ");
        return VE_DANH_SACH;
    }

    @PostMapping("/{id}/mac-dinh")
    public String datMacDinh(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable Long id,
                             HttpServletRequest request, RedirectAttributes ra) {
        diaChiService.datMacDinh(id, user.getId(), IpUtils.ipKhach(request));
        ra.addFlashAttribute("message", "Đã đổi địa chỉ mặc định");
        return VE_DANH_SACH;
    }

    @PostMapping("/{id}/xoa")
    public String xoa(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable Long id,
                      HttpServletRequest request, RedirectAttributes ra) {
        diaChiService.xoa(id, user.getId(), IpUtils.ipKhach(request));
        ra.addFlashAttribute("message", "Đã xóa địa chỉ");
        return VE_DANH_SACH;
    }

    /** Dia chi khong ton tai / khong phai cua khach -> ve danh sach, khong lo du lieu nguoi khac. */
    @ExceptionHandler(NghiepVuException.class)
    public String loiNghiepVu(NghiepVuException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", e.getMessage());
        return VE_DANH_SACH;
    }

    /** 2 tab cung doi mac dinh: UNIQUE mac_dinh_key chan ban ghi thu 2. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public String xungDot(HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", "Địa chỉ vừa được thay đổi, vui lòng thử lại");
        return VE_DANH_SACH;
    }

    private String hienForm(TaiKhoanPrincipal user, DiaChiForm form, Long id, boolean dangMacDinh, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("form", form);
        model.addAttribute("diaChiId", id);
        model.addAttribute("dangMacDinh", dangMacDinh);
        model.addAttribute("loaiDiaChis", LoaiDiaChi.values());
        model.addAttribute("soDaLuu", diaChiService.dem(user.getId()));
        model.addAttribute("soToiDa", DiaChiService.SO_DIA_CHI_TOI_DA);
        return "account/address-form";
    }
}
