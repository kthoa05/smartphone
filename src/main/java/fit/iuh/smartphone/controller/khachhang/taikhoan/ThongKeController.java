package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import fit.iuh.smartphone.service.khachhang.taikhoan.ThongKeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/** Tab "Thong ke" trong tai khoan: so lieu mua sam cua chinh khach, mac dinh 12 thang gan nhat. Chi doc MariaDB. */
@Controller
@RequestMapping("/tai-khoan/thong-ke")
@RequiredArgsConstructor
public class ThongKeController {

    private final ThongKeService thongKeService;
    private final HoSoService hoSoService;

    @GetMapping
    public String thongKe(@AuthenticationPrincipal TaiKhoanPrincipal user,
                          @RequestParam(required = false) String tu, @RequestParam(required = false) String den,
                          Model model) {
        var homNay = LocalDate.now();
        var tuMacDinh = homNay.minusMonths(12);
        var tuNgay = tuMacDinh;
        var denNgay = homNay;
        try {
            tuNgay = tu == null || tu.isBlank() ? tuMacDinh : LocalDate.parse(tu);
            denNgay = den == null || den.isBlank() ? homNay : LocalDate.parse(den);
            var loi = kiemTra(tuNgay, denNgay);
            if (loi != null) {
                model.addAttribute("error", loi);
                tuNgay = tuMacDinh;
                denNgay = homNay;
            }
        } catch (DateTimeParseException e) {
            model.addAttribute("error", "Ngày lọc không hợp lệ");
            tuNgay = tuMacDinh;
            denNgay = homNay;
        }
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("tk", thongKeService.thongKe(user.getId(), tuNgay, denNgay));
        return "account/statistics";
    }

    private static String kiemTra(LocalDate tu, LocalDate den) {
        if (tu.isAfter(den)) {
            return "Ngày bắt đầu phải trước ngày kết thúc";
        }
        if (ChronoUnit.MONTHS.between(tu.withDayOfMonth(1), den.withDayOfMonth(1)) >= ThongKeService.SO_THANG_TOI_DA) {
            return "Chỉ xem được tối đa " + ThongKeService.SO_THANG_TOI_DA + " tháng";
        }
        return null;
    }
}
