package fit.iuh.smartphone.controller.khachhang.theodoi;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.khachhang.theodoi.TrackingService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Nhan su kien tu static/js/tracking.js qua sendBeacon. Khach da tat theo doi thi khong ghi. */
@RestController
@Tag(name = "Theo dõi hành vi", description = "Nhận sự kiện xem/nhấp sản phẩm để gợi ý sản phẩm")
@RequiredArgsConstructor
public class TrackingController {

    public static final String COOKIE_TAT = "at_tracking";
    public static final String GIA_TRI_TAT = "tat";
    private static final int DO_DAI_TOI_DA = 8000;

    private final TrackingService trackingService;

    @Operation(summary = "Ghi sự kiện hành vi (sendBeacon)",
            description = "Luôn 204. Bỏ qua nếu cookie at_tracking=tat hoặc dữ liệu > 8000 ký tự")
    @PostMapping("/tracking/su-kien")
    public ResponseEntity<Void> nhanSuKien(@AuthenticationPrincipal TaiKhoanPrincipal user,
                                           @RequestParam String duLieu, HttpSession session,
                                           @CookieValue(name = COOKIE_TAT, required = false) String caiDat) {
        if (!GIA_TRI_TAT.equals(caiDat) && duLieu.length() <= DO_DAI_TOI_DA) {
            trackingService.ghiTuClient(duLieu, user == null ? null : user.getId(), session.getId());
        }
        return ResponseEntity.noContent().build();
    }
}
