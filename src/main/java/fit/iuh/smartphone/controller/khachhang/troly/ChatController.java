package fit.iuh.smartphone.controller.khachhang.troly;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import fit.iuh.smartphone.controller.chung.IpUtils;
import fit.iuh.smartphone.controller.khachhang.theodoi.TrackingController;
import fit.iuh.smartphone.dto.khachhang.troly.DonNhapView;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.theodoi.TrackingService;
import fit.iuh.smartphone.service.khachhang.troly.DonNhapService;
import fit.iuh.smartphone.service.khachhang.troly.TroLyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** API khung chat trợ lý AI cho Guest và Customer. CSRF lấy từ form trong fragments/chat-widget.html. */
@RestController
@RequestMapping("/chat")
@Tag(name = "Trợ lý AI (chat)", description = "Khung chat trợ lý AI cho Guest và Customer; Customer có thể tạo đơn nháp qua chat")
@RequiredArgsConstructor
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);
    /** Thuộc tính HttpSession giữ id phiên chat MongoDB của khách đã đăng nhập. */
    private static final String SESSION_PHIEN = "CHAT_PHIEN_ID";
    private static final String LOI_BAN = "Trợ lý đang bận, bạn thử lại sau ít phút hoặc gọi hotline 1800-AT nhé";

    private final TroLyService troLyService;
    private final DonNhapService donNhapService;
    private final TrackingService trackingService;

    @Operation(summary = "Gửi tin nhắn cho trợ lý AI",
            description = "200 {traLoi, donNhap?} | 400 tin nhắn rỗng/quá dài | 429 vượt lượt hỏi | 503 trợ lý chưa cấu hình/bận")
    /** Gửi 1 câu hỏi. Mã hội thoại = session id nên mỗi tab / phiên trình duyệt có bộ nhớ riêng. */
    @PostMapping("/tin-nhan")
    public ResponseEntity<Map<String, Object>> guiTinNhan(@AuthenticationPrincipal TaiKhoanPrincipal user,
                                                          @RequestParam String noiDung, HttpSession session,
                                                          HttpServletRequest request) {
        var cauHoi = noiDung.strip();
        if (!troLyService.isSanSang()) {
            return loi(HttpStatus.SERVICE_UNAVAILABLE, LOI_BAN);
        }
        if (cauHoi.isEmpty() || cauHoi.length() > TroLyService.DO_DAI_TOI_DA) {
            return loi(HttpStatus.BAD_REQUEST, "Tin nhắn cần từ 1 đến " + TroLyService.DO_DAI_TOI_DA + " ký tự");
        }
        try {
            // 1. Giới hạn lượt: khách theo id tài khoản, Guest theo IP
            troLyService.kiemTraLuot(user != null ? "u:" + user.getId() : "ip:" + IpUtils.ipKhach(request), user != null);
            // 2. Nhớ mã nháp trước khi hỏi, để sau đó biết AI có vừa gọi taoDonNhap không
            var nhapCu = donNhapService.maHienTai(session.getId());
            // 3. RAG + tool; khachHangId lấy từ JWT (principal), không lấy từ request
            var traLoi = troLyService.traLoi(session.getId(), cauHoi, user == null ? null : user.getId());
            // 4. Khách đã đăng nhập thì lưu lịch sử vào MongoDB; Guest chỉ có bộ nhớ Redis 2 giờ
            if (user != null) {
                var phienId = (String) session.getAttribute(SESSION_PHIEN);
                session.setAttribute(SESSION_PHIEN, troLyService.luuLichSu(phienId, user.getId(), cauHoi, traLoi));
            }
            var ketQua = new HashMap<String, Object>();
            ketQua.put("traLoi", traLoi);
            // 5. Có nháp mới thì trả kèm để chat.js hiện thẻ "Xác nhận đặt hàng"
            var nhapMoi = donNhapService.maHienTai(session.getId());
            if (user != null && nhapMoi != null && !nhapMoi.equals(nhapCu)) {
                ketQua.put("donNhap", donNhapService.xem(session.getId(), user.getId()));
            }
            return ResponseEntity.ok(ketQua);
        } catch (NghiepVuException e) {
            return loi(HttpStatus.TOO_MANY_REQUESTS, e.getMessage()); // hết lượt
        } catch (RuntimeException e) {
            // Gemini lỗi / hết hạn mức, pgvector tắt...: không lộ lỗi chi tiết cho khách
            log.error("Tro ly AI loi", e);
            return loi(HttpStatus.SERVICE_UNAVAILABLE, LOI_BAN);
        }
    }

    @Operation(summary = "Lịch sử chat của phiên hiện tại")
    /** Đọc bộ nhớ Redis của session để vẽ lại khung chat khi khách chuyển trang. */
    @GetMapping("/lich-su")
    public List<Map<String, String>> lichSu(HttpSession session) {
        return troLyService.lichSu(session.getId()).stream()
                .map(m -> Map.of("vaiTro", m.getMessageType() == MessageType.USER ? "khach" : "troLy", "noiDung", m.getText()))
                .toList();
    }

    /** Nháp đang chờ xác nhận, để hiện lại thẻ khi khách chuyển trang. */
    @Operation(summary = "Xem đơn nháp đang chờ xác nhận", description = "200 đơn nháp | 204 không có đơn nháp / chưa đăng nhập")
    @GetMapping("/don-nhap")
    public ResponseEntity<DonNhapView> donNhap(@AuthenticationPrincipal TaiKhoanPrincipal user, HttpSession session) {
        var nhap = user == null ? null : donNhapService.xem(session.getId(), user.getId());
        return nhap == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(nhap);
    }

    /** Bước duy nhất tạo đơn thật: chỉ gọi từ nút trên giao diện, trợ lý không có cách gọi. */
    @Operation(summary = "Xác nhận đơn nháp -> tạo đơn thật (COD)",
            description = "200 {maDon} | 401 chưa đăng nhập | 409 hết hàng / đơn nháp không hợp lệ")
    @PostMapping("/don-nhap/xac-nhan")
    public ResponseEntity<Map<String, Object>> xacNhan(@AuthenticationPrincipal TaiKhoanPrincipal user, HttpSession session,
                                                       @CookieValue(name = TrackingController.COOKIE_TAT, required = false) String caiDat) {
        if (user == null) {
            return loi(HttpStatus.UNAUTHORIZED, "Bạn cần đăng nhập để đặt hàng");
        }
        try {
            var maDon = donNhapService.xacNhan(session.getId(), user.getId());
            // ghi sự kiện mua hàng cho tracking, trừ khi khách đã tắt theo dõi
            if (!TrackingController.GIA_TRI_TAT.equals(caiDat)) {
                trackingService.ghiMuaHang(user.getId(), session.getId());
            }
            return ResponseEntity.ok(Map.of("maDon", maDon));
        } catch (NghiepVuException e) {
            return loi(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    /** Khách bấm Hủy trên thẻ đơn nháp. */
    @Operation(summary = "Hủy đơn nháp", description = "204 luôn thành công")
    @PostMapping("/don-nhap/huy")
    public ResponseEntity<Void> huyNhap(HttpSession session) {
        donNhapService.huy(session.getId());
        return ResponseEntity.noContent().build();
    }

    /** Body lỗi chung {"loi": "..."} để chat.js hiện bong bóng đỏ. */
    private static ResponseEntity<Map<String, Object>> loi(HttpStatus status, String thongBao) {
        return ResponseEntity.status(status).body(Map.of("loi", thongBao));
    }
}
