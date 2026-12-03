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

/** Tab "Lịch sử đơn hàng" trong khu tài khoản (đặc tả 2.3.3 + 2.3.4 đánh giá). */
@Controller
@RequestMapping("/tai-khoan/don-hang")
@RequiredArgsConstructor
public class DonHangController {

    private final LichSuDonHangService lichSuDonHangService;
    private final DanhGiaService danhGiaService;
    private final HoSoService hoSoService;
    private final DanhGiaProperties danhGiaProperties;
    private final DoiTraProperties doiTraProperties;

    /**
     * GET /tai-khoan/don-hang: danh sách đơn CỦA khách đang đăng nhập (id lấy từ JWT), lọc theo trạng thái, phân trang 10 đơn.
     * Kèm số đơn theo từng trạng thái (các tab) và danh sách lý do hủy cho hộp thoại hủy đơn.
     */
    @GetMapping
    public String danhSach(@AuthenticationPrincipal TaiKhoanPrincipal user,
                           @RequestParam(required = false) String trangThai,
                           @RequestParam(defaultValue = "0") int trang, Model model) {
        // Theo dõi yêu cầu đổi / trả nằm ở tab riêng /tai-khoan/doi-tra, ở đây chỉ lọc theo trạng thái đơn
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

    /** GET /tai-khoan/don-hang/{ma}: chi tiết 1 đơn. Chỉ tìm đơn theo mã + id khách, nên không xem được đơn của người khác. */
    @GetMapping("/{ma}")
    public String chiTiet(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma, Model model) {
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("ct", lichSuDonHangService.chiTiet(ma, user.getId()));
        model.addAttribute("lyDoHuy", LichSuDonHangService.LY_DO_HUY);
        model.addAttribute("soNgayDoiTra", doiTraProperties.getSoNgayDoiTra());
        return "account/order-detail";
    }

    /**
     * POST /tai-khoan/don-hang/{ma}/huy: khách hủy đơn (chỉ khi Chờ xác nhận / Đã xác nhận).
     * Gọi LichSuDonHangService.huyDon: khóa dòng đơn, hoàn tồn kho + lượt mã + AT Pay, ghi lịch sử. Xong redirect (PRG).
     */
    @PostMapping("/{ma}/huy")
    public String huyDon(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma,
                         @RequestParam(defaultValue = "") String lyDo, @RequestParam(defaultValue = "") String lyDoKhac,
                         @RequestParam(defaultValue = "false") boolean tuDanhSach,
                         HttpServletRequest request, RedirectAttributes ra) {
        // Hủy từ trang danh sách -> quay về danh sách; từ trang chi tiết -> về chi tiết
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

    // ---------- Đánh giá sản phẩm (đặc tả 2.3.4) ----------

    /**
     * GET /tai-khoan/don-hang/{ma}/danh-gia: form đánh giá cho các dòng CHƯA đánh giá của 1 đơn đã giao.
     * Đánh giá hết rồi thì chuyển sang trang "đã gửi".
     */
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

    /**
     * POST /tai-khoan/don-hang/{ma}/danh-gia: kiểm tra form (số sao, bình luận 20-2000 ký tự, ảnh/video) rồi lưu.
     * Gửi trùng (2 tab) thì UNIQUE chi_tiet_don_hang_id trong DB chặn -> DataIntegrityViolationException -> báo đã đánh giá.
     */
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
            // Gửi trùng (vd 2 tab): UNIQUE chi_tiet_don_hang_id chặn, tệp vừa ghi đã được xóa khi rollback
            ra.addFlashAttribute("error", "Sản phẩm này đã được đánh giá trước đó");
            return "redirect:/tai-khoan/don-hang/" + ma + "/danh-gia/da-gui";
        }
    }

    /**
     * GET .../danh-gia/thanh-cong: trang cảm ơn, chỉ hiện ngay sau khi gửi (dựa vào flash attribute "vuaGui").
     * F5 hoặc gõ thẳng URL thì flash đã mất -> chuyển sang trang "đã gửi".
     */
    @GetMapping("/{ma}/danh-gia/thanh-cong")
    public String danhGiaThanhCong(@AuthenticationPrincipal TaiKhoanPrincipal user, @PathVariable String ma, Model model) {
        // id đánh giá vừa gửi (flash attribute từ POST); không có = F5 / vào thẳng URL
        if (!(model.getAttribute("vuaGui") instanceof List<?> ds) || ds.isEmpty()) {
            return "redirect:/tai-khoan/don-hang/" + ma + "/danh-gia/da-gui"; // F5 lại trang cảm ơn
        }
        var don = danhGiaService.layDonDaGiao(ma, user.getId());
        model.addAttribute("hoSo", hoSoService.layHoSo(user.getId()));
        model.addAttribute("don", don);
        var vuaGui = ds.stream().map(o -> ((Number) o).longValue()).toList();
        model.addAttribute("dongs", danhGiaService.layVuaGui(don, vuaGui));
        return "account/review-success";
    }

    /** GET .../danh-gia/da-gui: xem các đánh giá đã gửi của đơn. */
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

    /** Đơn không tồn tại / không phải của khách / sai trạng thái -> về danh sách kèm thông báo. */
    @ExceptionHandler(NghiepVuException.class)
    public String loiNghiepVu(NghiepVuException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", e.getMessage());
        return "redirect:/tai-khoan/don-hang";
    }

    /** Đưa dữ liệu cần cho form đánh giá vào model rồi trả view (dùng chung cho lần mở đầu và khi form có lỗi). */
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
