package fit.iuh.smartphone.controller.khachhang.dathang;

import fit.iuh.smartphone.controller.chung.IpUtils;
import fit.iuh.smartphone.dto.khachhang.dathang.DatHangForm;
import fit.iuh.smartphone.entity.donhang.PhuongThucThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.repository.donhang.ThanhToanRepository;
import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.atpay.AtPayService;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import fit.iuh.smartphone.service.khachhang.dathang.KhuyenMaiService;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.thanhtoan.VnPayService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.CookieValue;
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
 * Đặt hàng & thanh toán (Customer). Luồng:
 * GET /checkout (từ giỏ) | GET /checkout/mua-ngay (từ nút Mua ngay) -> POST /checkout (hanhDong=dat-hang)
 * -> COD: /checkout/thanh-cong/{ma}
 * -> VNPay: cổng VNPay (hoặc /checkout/vnpay-mock khi giả lập) -> /checkout/vnpay-return
 *    -> thanh-cong hoặc cho-thanh-toan (thanh toán lại trong 15 phút, quá hạn job tự hủy đơn).
 */
@Controller
@RequestMapping("/checkout")
@RequiredArgsConstructor
public class CheckoutController {

    private static final String SDT_PATTERN = "^0\\d{9}$";

    private final GioHangService gioHangService;
    private final DatHangService datHangService;
    private final KhuyenMaiService khuyenMaiService;
    private final AtPayService atPayService;
    private final DiaChiGiaoHangRepository diaChiRepository;
    private final VnPayService vnPayService;
    private final ThanhToanRepository thanhToanRepository;

    /** Trang đặt hàng từ giỏ (chỉ các dòng đang tích chọn). Cần ROLE_CUSTOMER, guest bị chuyển về /login. */
    @GetMapping
    public String trangDatHang(@AuthenticationPrincipal TaiKhoanPrincipal user, HttpSession session,
                               Model model, RedirectAttributes ra) {
        return moTrang(user, false, session, model, ra);
    }

    /** Đặt hàng từ nút "Mua ngay": chỉ có sản phẩm đó, giỏ hàng giữ nguyên. */
    @GetMapping("/mua-ngay")
    public String trangMuaNgay(@AuthenticationPrincipal TaiKhoanPrincipal user, HttpSession session,
                               Model model, RedirectAttributes ra) {
        return moTrang(user, true, session, model, ra);
    }

    /** Mở trang lần đầu: điền sẵn địa chỉ mặc định, tên + SĐT của khách, mã đã chọn ở trang giỏ. */
    private String moTrang(TaiKhoanPrincipal user, boolean muaNgay, HttpSession session,
                           Model model, RedirectAttributes ra) {
        if (gioDat(session, muaNgay).isEmpty()) {
            return khongCoGiDeDat(muaNgay, session, ra);
        }
        var khach = datHangService.layKhach(user.getId());
        var form = new DatHangForm();
        var soDiaChi = diaChiRepository.findByKhachHangIdOrderByLaMacDinhDescIdAsc(user.getId());
        if (!soDiaChi.isEmpty()) {
            form.setDiaChiId(soDiaChi.get(0).getId());
        }
        if (!muaNgay) {
            form.setMaKhuyenMai(gioHangService.layMa(session)); // mã khách đã áp ở trang giỏ
        }
        form.setTenNguoiNhan(khach.getTaiKhoan().getHoTen());
        form.setSoDienThoaiNhan(khach.getTaiKhoan().getSoDienThoai());
        return hienTrang(khach, form, muaNgay, session, model);
    }

    /**
     * 1 form duy nhất, nút bấm quyết định hành động: tăng/giảm/xóa dòng giỏ, áp/bỏ mã, đặt hàng.
     * Các hành động khác đặt hàng chỉ tính lại và hiện lại trang (giữ dữ liệu đã nhập).
     * muaNgay=true: thao tác trên sản phẩm "Mua ngay" thay vì giỏ hàng.
     */
    @PostMapping
    public String xuLy(@AuthenticationPrincipal TaiKhoanPrincipal user,
                       @ModelAttribute("form") DatHangForm form, BindingResult br,
                       @RequestParam(defaultValue = "cap-nhat") String hanhDong,
                       @RequestParam(defaultValue = "false") boolean muaNgay,
                       HttpSession session, HttpServletRequest request, Model model, RedirectAttributes ra) {
        if (gioDat(session, muaNgay).isEmpty()) { // vd bấm Back quay lại trang đã đặt xong
            return khongCoGiDeDat(muaNgay, session, ra);
        }
        var khach = datHangService.layKhach(user.getId());
        try {
            if (hanhDong.startsWith("tang:") || hanhDong.startsWith("giam:")) {
                var phienBanId = Long.valueOf(hanhDong.substring(5));
                var hienTai = gioDat(session, muaNgay).getOrDefault(phienBanId, 0);
                var soLuongMoi = hienTai + (hanhDong.startsWith("tang:") ? 1 : -1);
                if (muaNgay) {
                    gioHangService.capNhatMuaNgay(session, phienBanId, soLuongMoi);
                } else {
                    gioHangService.capNhat(session, phienBanId, soLuongMoi);
                }
            } else if (hanhDong.startsWith("xoa:") && !muaNgay) {
                gioHangService.xoa(session, Long.valueOf(hanhDong.substring(4)));
            } else if (hanhDong.startsWith("chon-ma:")) {
                form.setMaKhuyenMai(hanhDong.substring(8));
            } else if (hanhDong.equals("bo-ma")) {
                form.setMaKhuyenMai(null);
            } else if (hanhDong.equals("dat-hang")) {
                return datHang(user, khach, form, br, muaNgay, session, request, model);
            }
        } catch (NghiepVuException | NumberFormatException e) {
            model.addAttribute("error", e.getMessage());
        }
        if (gioDat(session, muaNgay).isEmpty()) {
            if (!muaNgay && !gioHangService.trong(session)) { // còn sp trong giỏ nhưng đã bỏ hết sp đang chọn
                ra.addFlashAttribute("error", "Bạn chưa chọn sản phẩm nào để đặt hàng");
                return "redirect:/cart";
            }
            ra.addFlashAttribute("message", "Giỏ hàng đã trống");
            return "redirect:/";
        }
        if (!muaNgay) {
            gioHangService.datMa(session, form.getMaKhuyenMai()); // giữ mã đồng bộ giữa trang giỏ và trang đặt hàng
        }
        return hienTrang(khach, form, muaNgay, session, model);
    }

    /**
     * Nút "Đặt hàng": kiểm tra form -> DatHangService.datHang (1 transaction) -> xóa các dòng vừa đặt khỏi giỏ
     * -> COD: redirect trang thành công; VNPay: redirect sang cổng VNPay (đơn giữ hàng 15 phút).
     * Lỗi nghiệp vụ (hết hàng, hết lượt mã...) thì hiện lại trang với thông báo; đơn chưa được tạo nên không cần redirect.
     */
    private String datHang(TaiKhoanPrincipal user, KhachHang khach, DatHangForm form, BindingResult br, boolean muaNgay,
                           HttpSession session, HttpServletRequest request, Model model) {
        kiemTraForm(form, br);
        if (br.hasErrors()) {
            model.addAttribute("error", "Vui lòng kiểm tra lại thông tin đặt hàng");
            return hienTrang(khach, form, muaNgay, session, model);
        }
        try {
            var don = datHangService.datHang(user.getId(), form, gioDat(session, muaNgay));
            if (muaNgay) {
                gioHangService.xoaMuaNgay(session);
            } else {
                gioHangService.xoaDaChon(session); // chỉ bỏ các món vừa đặt, món không chọn vẫn còn trong giỏ
            }
            if (don.getPhuongThucThanhToan() == PhuongThucThanhToan.VNPAY) {
                // Đơn đã tạo (giữ hàng 15 phút) -> chuyển sang cổng VNPay
                return "redirect:" + vnPayService.taoUrlThanhToan(don.getMaDonHang(), user.getId(),
                        IpUtils.ipKhach(request), returnUrl());
            }
            // Mua ngay: kèm cờ muaNgay=true để trang thành công hiện đúng thanh tiến trình
            return "redirect:/checkout/thanh-cong/" + don.getMaDonHang() + (muaNgay ? "?muaNgay=true" : "");
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return hienTrang(khach, form, muaNgay, session, model);
        }
    }

    /**
     * GET /checkout/thanh-cong/{ma}: trang đặt hàng thành công. Chỉ xem được đơn CỦA MÌNH (layDonCuaKhach).
     * Đơn VNPay chưa trả tiền thì chuyển sang trang chờ thanh toán.
     */
    @GetMapping("/thanh-cong/{maDonHang}")
    public String thanhCong(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String maDonHang,
                            @RequestParam(defaultValue = "false") boolean muaNgay, Model model) {
        var don = datHangService.layDonCuaKhach(maDonHang, user.getId());
        if (don.getPhuongThucThanhToan() == PhuongThucThanhToan.VNPAY
                && don.getTrangThaiThanhToan() != TrangThaiThanhToan.DA_THANH_TOAN) {
            return "redirect:/checkout/cho-thanh-toan/" + maDonHang;
        }
        model.addAttribute("thanhToan", thanhToanRepository.findFirstByDonHangIdOrderByIdDesc(don.getId()).orElse(null));
        model.addAttribute("muaNgay", muaNgay);
        model.addAttribute("don", don);
        model.addAttribute("anhChiTiet", datHangService.layAnhChiTiet(don));
        model.addAttribute("email", user.getEmail());
        return "checkout/success";
    }

    // ---------- VNPay (đặc tả 2.3.2) ----------

    /** Thanh toán lại VNPay (lần trước thất bại / khách hủy) trong hạn 15 phút. */
    @PostMapping("/{maDonHang}/thanh-toan-lai")
    public String thanhToanLai(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String maDonHang,
                               HttpServletRequest request, RedirectAttributes ra) {
        try {
            return "redirect:" + vnPayService.taoUrlThanhToan(maDonHang, user.getId(), IpUtils.ipKhach(request), returnUrl());
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/checkout/cho-thanh-toan/" + maDonHang;
        }
    }

    /** VNPay chuyển trình duyệt về đây sau khi khách thanh toán / hủy. Ghi nhận giống IPN (idempotent). */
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

    /**
     * GET /checkout/cho-thanh-toan/{ma}: trang chờ thanh toán VNPay, có đếm ngược hạn 15 phút và nút thanh toán lại.
     * Đơn đã trả tiền hoặc là COD thì chuyển sang trang thành công.
     */
    @GetMapping("/cho-thanh-toan/{maDonHang}")
    public String choThanhToan(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String maDonHang, Model model) {
        var don = datHangService.layDonCuaKhach(maDonHang, user.getId());
        if (don.getTrangThaiThanhToan() == TrangThaiThanhToan.DA_THANH_TOAN
                || don.getPhuongThucThanhToan() == PhuongThucThanhToan.COD) {
            return "redirect:/checkout/thanh-cong/" + maDonHang;
        }
        var now = LocalDateTime.now();
        model.addAttribute("don", don);
        model.addAttribute("daHuy", don.getTrangThai() == TrangThaiDonHang.DA_HUY);
        model.addAttribute("choPhepThanhToan", don.choPhepThanhToanVnPay(now));
        model.addAttribute("conLaiGiay", don.getHanThanhToan() == null ? 0
                : Math.max(0, Duration.between(now, don.getHanThanhToan()).getSeconds()));
        return "checkout/payment-pending";
    }

    // ---------- Cổng VNPay giả lập (CHỈ khi VNPAY_MOCK=true) ----------

    /**
     * GET /checkout/vnpay-mock: cổng VNPay GIẢ LẬP (chỉ bật khi VNPAY_MOCK=true, không thì 404).
     * Vẫn kiểm chữ ký như cổng thật, hiện số tiền (vnp_Amount chia 100) và 2 nút Thành công / Thất bại.
     */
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

    /**
     * POST /checkout/vnpay-mock: khách bấm Thành công / Thất bại trên cổng giả lập.
     * Tạo bộ tham số kết quả có chữ ký giống VNPay thật rồi chuyển về vnp_ReturnUrl (đã nằm trong phần được ký nên không bị sửa).
     */
    @PostMapping("/vnpay-mock")
    public String vnPayMockKetQua(@RequestParam Map<String, String> params, @RequestParam boolean thanhCong,
                                  RedirectAttributes ra) {
        if (!vnPayService.laGiaLap()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        // vnp_ReturnUrl nằm trong phần đã ký -> không bị sửa thành link ngoài
        if (!vnPayService.chuKyHopLe(params)) {
            ra.addFlashAttribute("error", "Sai chữ ký yêu cầu thanh toán");
            return "redirect:/";
        }
        return "redirect:" + params.get("vnp_ReturnUrl") + "?" + vnPayService.taoKetQuaGiaLap(params, thanhCong);
    }

    /** Đơn không tồn tại / không phải của khách -> về trang chủ kèm thông báo (không lộ đơn người khác). */
    @ExceptionHandler(NghiepVuException.class)
    public String loiNghiepVu(NghiepVuException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", e.getMessage());
        return "redirect:/";
    }

    // ---------- Hàm phụ ----------

    /** URL đầy đủ của /checkout/vnpay-return (VNPay chuyển trình duyệt về đây sau khi thanh toán). */
    private static String returnUrl() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().path("/checkout/vnpay-return").toUriString();
    }

    /** Các dòng đang đặt: sản phẩm "Mua ngay" hoặc giỏ hàng. */
    private Map<Long, Integer> gioDat(HttpSession session, boolean muaNgay) {
        return muaNgay ? gioHangService.layMuaNgay(session) : gioHangService.layGioDaChon(session);
    }

    /** Không có dòng nào để đặt: giỏ vẫn còn hàng nhưng chưa tích chọn -> về giỏ; giỏ trống -> về trang chủ. */
    private String khongCoGiDeDat(boolean muaNgay, HttpSession session, RedirectAttributes ra) {
        if (!muaNgay && !gioHangService.trong(session)) {
            ra.addFlashAttribute("error", "Vui lòng tích chọn ít nhất 1 sản phẩm trong giỏ hàng để đặt hàng");
            return "redirect:/cart";
        }
        ra.addFlashAttribute("error", "Giỏ hàng đang trống, hãy chọn sản phẩm trước khi đặt hàng");
        return "redirect:/";
    }

    /** Vẽ trang checkout/index: tính lại dòng + tiền từ MariaDB, số dư AT Pay, sổ địa chỉ, danh sách voucher dùng được. */
    private String hienTrang(KhachHang khach, DatHangForm form, boolean muaNgay, HttpSession session, Model model) {
        var dongs = gioHangService.taoDong(gioDat(session, muaNgay));
        var tomTat = datHangService.tinhTomTat(khach, dongs, form.getMaKhuyenMai());
        model.addAttribute("muaNgay", muaNgay);
        model.addAttribute("form", form);
        model.addAttribute("tomTat", tomTat);
        model.addAttribute("khach", khach);
        // AT Pay tự động trừ vào đơn: tiền AT Pay sẽ dùng + số khách còn phải trả
        var soDuAtPay = atPayService.laySoDu(khach.getTaiKhoanId());
        var tienAtPay = atPayService.tinhTienApDung(khach.getTaiKhoanId(), tomTat.tongThanhToan());
        model.addAttribute("soDuAtPay", soDuAtPay);
        model.addAttribute("tienAtPay", tienAtPay);
        model.addAttribute("canThanhToan", tomTat.tongThanhToan().subtract(tienAtPay));
        model.addAttribute("soDiaChi", diaChiRepository.findByKhachHangIdOrderByLaMacDinhDescIdAsc(khach.getTaiKhoanId()));
        var maDangDung = tomTat.khuyenMai() == null ? null : tomTat.khuyenMai().getMaKhuyenMai();
        model.addAttribute("vouchers", khuyenMaiService.dsVoucher(khach, dongs, tomTat.tamTinh(), maDangDung));
        return "checkout/index";
    }

    /** Kiểm tra form phía server: ghi chú tối đa 500 ký tự; nếu nhập địa chỉ mới thì bắt buộc tên, địa chỉ, SĐT 10 số bắt đầu bằng 0. */
    private void kiemTraForm(DatHangForm form, BindingResult br) {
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

    /** Kiểm tra 1 ô bắt buộc: rỗng -> lỗi "message"; dài quá maxLength -> lỗi "Tối đa N ký tự". */
    private static void batBuoc(BindingResult br, String field, String value, String message, int maxLength) {
        if (value == null || value.isBlank()) {
            br.rejectValue(field, "required", message);
        } else if (value.trim().length() > maxLength) {
            br.rejectValue(field, "size", "Tối đa " + maxLength + " ký tự");
        }
    }
}