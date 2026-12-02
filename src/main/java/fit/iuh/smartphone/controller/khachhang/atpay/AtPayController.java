package fit.iuh.smartphone.controller.khachhang.atpay;

import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.atpay.AtPayService;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

/** Màn hình AT Pay của khách: số dư, lịch sử cộng / trừ, lọc theo tab và khoảng ngày. */
@Controller
@RequestMapping("/tai-khoan/at-pay")
@RequiredArgsConstructor
public class AtPayController {

    private final AtPayService atPayService;
    private final HoSoService hoSoService;

    @GetMapping
    public String xem(@AuthenticationPrincipal TaiKhoanPrincipal user,
                      @RequestParam(defaultValue = "tat-ca") String loai,
                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tu,
                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate den,
                      @RequestParam(defaultValue = "0") int trang, Model model) {
        var loc = loai.equals(AtPayService.LOC_TIEN_VAO) || loai.equals(AtPayService.LOC_TIEN_RA) ? loai : "tat-ca";
        try {
            model.addAttribute("v", atPayService.xem(user.getId(), loc, tu, den, trang));
        } catch (NghiepVuException e) {
            // Khoảng ngày sai: báo lỗi, hiện lại toàn bộ lịch sử
            model.addAttribute("error", e.getMessage());
            model.addAttribute("v", atPayService.xem(user.getId(), loc, null, null, 0));
            tu = null;
            den = null;
        }
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("loc", loc);
        model.addAttribute("tu", tu);
        model.addAttribute("den", den);
        return "account/at-pay";
    }
}
