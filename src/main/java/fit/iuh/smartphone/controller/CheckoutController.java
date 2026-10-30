package fit.iuh.smartphone.controller;

import fit.iuh.smartphone.dto.DatHangForm;
import fit.iuh.smartphone.entity.KhachHang;
import fit.iuh.smartphone.entity.PhuongThucThanhToan;
import fit.iuh.smartphone.entity.TrangThaiDonHang;
import fit.iuh.smartphone.entity.TrangThaiThanhToan;
import fit.iuh.smartphone.repository.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.repository.ThanhToanRepository;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.DatHangService;
import fit.iuh.smartphone.service.GioHangService;
import fit.iuh.smartphone.service.KhuyenMaiService;
import fit.iuh.smartphone.service.NghiepVuException;
import fit.iuh.smartphone.service.VnPayService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.RequestContextUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Dat hang & thanh toan (Customer). Luong:
 * GET /checkout -> POST /checkout (hanhDong=dat-hang) -> COD: /checkout/thanh-cong/{ma}
 * | VNPay: cong VNPay -> /checkout/vnpay-return -> thanh-cong hoac cho-thanh-toan (thanh toan lai trong 15 phut).
 */
@Controller
@RequestMapping("/checkout")
@RequiredArgsConstructor
public class CheckoutController {

    private static final String SDT_PATTERN = "^0\\d{9}$";

    private final GioHangService gioHangService;
    private final DatHangService datHangService;
    private final KhuyenMaiService khuyenMaiService;
    private final VnPayService vnPayService;
    private final DiaChiGiaoHangRepository diaChiRepository;
    private final ThanhToanRepository thanhToanRepository;

    @GetMapping
    public String trangDatHang(@AuthenticationPrincipal TaiKhoanPrincipal user, HttpSession session,
                               Model model, RedirectAttributes ra) {
        if (gioHangService.trong(session)) {
            ra.addFlashAttribute("error", "Giỏ hàng đang trống, hãy chọn sản phẩm trước khi đặt hàng");
            return "redirect:/";
        }
        var khach = datHangService.layKhach(user.getId());
        var form = new DatHangForm();
        var soDiaChi = diaChiRepository.findByKhachHangIdOrderByLaMacDinhDescIdAsc(user.getId());
        if (!soDiaChi.isEmpty()) {
            form.setDiaChiId(soDiaChi.get(0).getId());
        }
        form.setMaKhuyenMai(gioHangService.layMa(session)); // ma khach da ap o trang gio
        form.setTenNguoiNhan(khach.getTaiKhoan().getHoTen());
        form.setSoDienThoaiNhan(khach.getTaiKhoan().getSoDienThoai());
        return hienTrang(khach, form, session, model);
    }

    /**
     * 1 form duy nhat, nut bam quyet dinh hanh dong: tang/giam/xoa dong gio, ap/bo ma, dat hang.
     * Cac hanh dong khac dat hang chi tinh lai va hien lai trang (giu du lieu da nhap).
     */
    @PostMapping
    public String xuLy(@AuthenticationPrincipal TaiKhoanPrincipal user,
                       @ModelAttribute("form") DatHangForm form, BindingResult br,
                       @RequestParam(defaultValue = "cap-nhat") String hanhDong,
                       HttpSession session, HttpServletRequest request, Model model, RedirectAttributes ra) {
        var khach = datHangService.layKhach(user.getId());
        try {
            if (hanhDong.startsWith("tang:") || hanhDong.startsWith("giam:")) {
                var phienBanId = Long.valueOf(hanhDong.substring(5));
                var hienTai = gioHangService.layGio(session).getOrDefault(phienBanId, 0);
                gioHangService.capNhat(session, phienBanId, hienTai + (hanhDong.startsWith("tang:") ? 1 : -1));
            } else if (hanhDong.startsWith("xoa:")) {
                gioHangService.xoa(session, Long.valueOf(hanhDong.substring(4)));
            } else if (hanhDong.startsWith("chon-ma:")) {
                form.setMaKhuyenMai(hanhDong.substring(8));
            } else if (hanhDong.equals("bo-ma")) {
                form.setMaKhuyenMai(null);
            } else if (hanhDong.equals("dat-hang")) {
                return datHang(user, khach, form, br, session, request, model);
            }
        } catch (NghiepVuException | NumberFormatException e) {
            model.addAttribute("error", e.getMessage());
        }
        if (gioHangService.trong(session)) {
            ra.addFlashAttribute("message", "Giỏ hàng đã trống");
            return "redirect:/";
        }
        gioHangService.datMa(session, form.getMaKhuyenMai()); // giu ma dong bo giua trang gio va trang dat hang
        return hienTrang(khach, form, session, model);
    }

    private String datHang(TaiKhoanPrincipal user, KhachHang khach, DatHangForm form, BindingResult br,
                           HttpSession session, HttpServletRequest request, Model model) {
        kiemTraForm(form, br);
        if (br.hasErrors()) {
            model.addAttribute("error", "Vui lòng kiểm tra lại thông tin đặt hàng");
            return hienTrang(khach, form, session, model);
        }
        try {
            var don = datHangService.datHang(user.getId(), form, gioHangService.layGio(session));
            gioHangService.lamTrong(session);
            if (don.getPhuongThucThanhToan() == PhuongThucThanhToan.VNPAY) {
                return "redirect:" + vnPayService.taoUrlThanhToan(don.getMaDonHang(), user.getId(), ipKhach(request), returnUrl());
            }
            return "redirect:/checkout/thanh-cong/" + don.getMaDonHang();
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return hienTrang(khach, form, session, model);
        }
    }

    /** Thanh toan lai VNPay (lan truoc that bai / khach huy) trong han 15 phut. */
    @PostMapping("/{maDonHang}/thanh-toan-lai")
    public String thanhToanLai(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String maDonHang,
                               HttpServletRequest request, RedirectAttributes ra) {
        try {
            return "redirect:" + vnPayService.taoUrlThanhToan(maDonHang, user.getId(), ipKhach(request), returnUrl());
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/checkout/cho-thanh-toan/" + maDonHang;
        }
    }

    /** VNPay chuyen trinh duyet ve day sau khi khach thanh toan / huy. */
    @GetMapping("/vnpay-return")
    public String vnPayReturn(@RequestParam Map<String, String> params, RedirectAttributes ra) {
        var ketQua = vnPayService.xuLyKetQua(params);
        if (ketQua.maDonHang() == null) {
            ra.addFlashAttribute("error", "Kết quả thanh toán không hợp lệ");
            return "redirect:/";
        }
        if (ketQua.thanhCong()) {
            return "redirect:/checkout/thanh-cong/" + ketQua.maDonHang();
        }
        ra.addFlashAttribute("error", "Thanh toán VNPay chưa thành công. Bạn có thể thanh toán lại trước khi đơn hết hạn.");
        return "redirect:/checkout/cho-thanh-toan/" + ketQua.maDonHang();
    }

    @GetMapping("/thanh-cong/{maDonHang}")
    public String thanhCong(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String maDonHang, Model model) {
        var don = datHangService.layDonCuaKhach(maDonHang, user.getId());
        if (don.getPhuongThucThanhToan() == PhuongThucThanhToan.VNPAY
                && don.getTrangThaiThanhToan() != TrangThaiThanhToan.DA_THANH_TOAN) {
            return "redirect:/checkout/cho-thanh-toan/" + maDonHang;
        }
        model.addAttribute("don", don);
        model.addAttribute("anhChiTiet", datHangService.layAnhChiTiet(don));
        model.addAttribute("email", user.getEmail());
        model.addAttribute("thanhToan", thanhToanRepository.findFirstByDonHangIdOrderByIdDesc(don.getId()).orElse(null));
        return "checkout/success";
    }

    @GetMapping("/cho-thanh-toan/{maDonHang}")
    public String choThanhToan(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String maDonHang, Model model) {
        var don = datHangService.layDonCuaKhach(maDonHang, user.getId());
        if (don.getTrangThaiThanhToan() == TrangThaiThanhToan.DA_THANH_TOAN || don.getPhuongThucThanhToan() == PhuongThucThanhToan.COD) {
            return "redirect:/checkout/thanh-cong/" + maDonHang;
        }
        model.addAttribute("don", don);
        model.addAttribute("anhChiTiet", datHangService.layAnhChiTiet(don));
        model.addAttribute("daHuy", don.getTrangThai() == TrangThaiDonHang.DA_HUY);
        var now = LocalDateTime.now();
        model.addAttribute("choPhepThanhToan", don.choPhepThanhToanVnPay(now));
        model.addAttribute("conLaiGiay", don.getHanThanhToan() == null ? 0
                : Math.max(0, Duration.between(now, don.getHanThanhToan()).getSeconds()));
        return "checkout/payment-pending";
    }

    // ---------- Cong VNPay gia lap (CHI khi app.vnpay.mock=true) ----------

    @GetMapping("/vnpay-mock")
    public String vnPayMock(@RequestParam Map<String, String> params, Model model) {
        if (!vnPayService.laGiaLap()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!vnPayService.chuKyHopLe(params)) {
            model.addAttribute("error", "Sai chữ ký yêu cầu thanh toán");
        }
        model.addAttribute("params", params);
        model.addAttribute("soTien", new BigDecimal(params.getOrDefault("vnp_Amount", "0")).movePointLeft(2));
        return "checkout/vnpay-mock";
    }

    @PostMapping("/vnpay-mock")
    public String vnPayMockKetQua(@RequestParam Map<String, String> params, @RequestParam boolean thanhCong) {
        if (!vnPayService.laGiaLap()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!vnPayService.chuKyHopLe(params)) {
            return "redirect:/checkout/vnpay-return";
        }
        return "redirect:" + params.get("vnp_ReturnUrl") + "?" + vnPayService.taoKetQuaGiaLap(params, thanhCong);
    }

    /** Don khong ton tai / khong phai cua khach -> ve trang chu kem thong bao (khong lo don nguoi khac). */
    @ExceptionHandler(NghiepVuException.class)
    public String loiNghiepVu(NghiepVuException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", e.getMessage());
        return "redirect:/";
    }

    // ---------- helpers ----------

    private String hienTrang(KhachHang khach, DatHangForm form, HttpSession session, Model model) {
        var tomTat = datHangService.tinhTomTat(khach, gioHangService.layDong(session), form.getMaKhuyenMai());
        model.addAttribute("form", form);
        model.addAttribute("tomTat", tomTat);
        model.addAttribute("khach", khach);
        model.addAttribute("soDiaChi", diaChiRepository.findByKhachHangIdOrderByLaMacDinhDescIdAsc(khach.getTaiKhoanId()));
        model.addAttribute("goiYMa", khuyenMaiService.goiYChoKhach(khach));
        return "checkout/index";
    }

    private void kiemTraForm(DatHangForm form, BindingResult br) {
        if (form.getPhuongThucThanhToan() == null) {
            br.rejectValue("phuongThucThanhToan", "required", "Vui lòng chọn phương thức thanh toán");
        }
        if (form.getGhiChu() != null && form.getGhiChu().length() > 500) {
            br.rejectValue("ghiChu", "size", "Ghi chú tối đa 500 ký tự");
        }
        if (!form.dungDiaChiMoi()) {
            return;
        }
        batBuoc(br, "tenNguoiNhan", form.getTenNguoiNhan(), "Vui lòng nhập tên người nhận", 150);
        batBuoc(br, "diaChiCuThe", form.getDiaChiCuThe(), "Vui lòng nhập số nhà, tên đường", 255);
        batBuoc(br, "phuongXa", form.getPhuongXa(), "Vui lòng nhập phường / xã", 100);
        batBuoc(br, "tinhThanh", form.getTinhThanh(), "Vui lòng chọn tỉnh / thành phố", 100);
        var sdt = form.getSoDienThoaiNhan() == null ? "" : form.getSoDienThoaiNhan().trim();
        if (!sdt.matches(SDT_PATTERN)) {
            br.rejectValue("soDienThoaiNhan", "pattern", "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0");
        }
    }

    private static void batBuoc(BindingResult br, String field, String value, String message, int maxLength) {
        if (value == null || value.isBlank()) {
            br.rejectValue(field, "required", message);
        } else if (value.trim().length() > maxLength) {
            br.rejectValue(field, "size", "Tối đa " + maxLength + " ký tự");
        }
    }

    private static String returnUrl() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().path("/checkout/vnpay-return").toUriString();
    }

    private static String ipKhach(HttpServletRequest request) {
        var forwarded = request.getHeader("X-Forwarded-For");
        var ip = forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim() : request.getRemoteAddr();
        return "0:0:0:0:0:0:0:1".equals(ip) ? "127.0.0.1" : ip;
    }
}
