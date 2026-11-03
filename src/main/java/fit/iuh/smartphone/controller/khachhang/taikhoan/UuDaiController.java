package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.repository.taikhoan.HangThanhVienRepository;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.dathang.KhuyenMaiService;
import fit.iuh.smartphone.service.khachhang.taikhoan.HoSoService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Tab "Uu dai AT Club & Edu" (dac ta 2.3.6): hang thanh vien, voucher cua khach, trang thai Edu. Chi doc MariaDB. */
@Controller
@RequestMapping("/tai-khoan/uu-dai")
@RequiredArgsConstructor
public class UuDaiController {

    private static final String MA_EDU = "EDU5";

    private final HoSoService hoSoService;
    private final KhuyenMaiService khuyenMaiService;
    private final HangThanhVienRepository hangRepository;

    @GetMapping
    public String trangUuDai(@AuthenticationPrincipal TaiKhoanPrincipal user, Model model) {
        var hoSo = hoSoService.layHoSo(user.getId());
        var vouchers = khuyenMaiService.voucherCuaTaiKhoan(hoSo.khach());
        model.addAttribute("hoSo", hoSo);
        model.addAttribute("cacHang", hangRepository.findAllByOrderByThuTuAsc());
        model.addAttribute("vouchers", vouchers);
        model.addAttribute("eduConDung", vouchers.stream().anyMatch(km -> MA_EDU.equals(km.getMaKhuyenMai())));
        return "account/benefits";
    }
}
