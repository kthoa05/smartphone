package fit.iuh.smartphone.controller;

import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.NghiepVuException;
import fit.iuh.smartphone.service.TroLyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** API khung chat tro ly AI cho Guest va Customer. CSRF lay tu form trong fragments/chat-widget.html. */
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);
    private static final String SESSION_PHIEN = "CHAT_PHIEN_ID";
    private static final String LOI_BAN = "Trợ lý đang bận, bạn thử lại sau ít phút hoặc gọi hotline 1800-AT nhé";

    private final TroLyService troLyService;

    @PostMapping("/tin-nhan")
    public ResponseEntity<Map<String, String>> guiTinNhan(@AuthenticationPrincipal TaiKhoanPrincipal user,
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
            troLyService.kiemTraLuot(user != null ? "u:" + user.getId() : "ip:" + IpUtils.ipKhach(request), user != null);
            var traLoi = troLyService.traLoi(session.getId(), cauHoi, user == null ? null : user.getId());
            if (user != null) {
                var phienId = (String) session.getAttribute(SESSION_PHIEN);
                session.setAttribute(SESSION_PHIEN, troLyService.luuLichSu(phienId, user.getId(), cauHoi, traLoi));
            }
            return ResponseEntity.ok(Map.of("traLoi", traLoi));
        } catch (NghiepVuException e) {
            return loi(HttpStatus.TOO_MANY_REQUESTS, e.getMessage());
        } catch (RuntimeException e) {
            log.error("Tro ly AI loi", e);
            return loi(HttpStatus.SERVICE_UNAVAILABLE, LOI_BAN);
        }
    }

    @GetMapping("/lich-su")
    public List<Map<String, String>> lichSu(HttpSession session) {
        return troLyService.lichSu(session.getId()).stream()
                .map(m -> Map.of("vaiTro", m.getMessageType() == MessageType.USER ? "khach" : "troLy", "noiDung", m.getText()))
                .toList();
    }

    private static ResponseEntity<Map<String, String>> loi(HttpStatus status, String thongBao) {
        return ResponseEntity.status(status).body(Map.of("loi", thongBao));
    }
}
