package fit.iuh.smartphone.controller.quantri.ai;

import fit.iuh.smartphone.service.chung.ai.NoiDungVectorService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Thao tác quản trị phần AI. Quyền ROLE_ADMIN do luật /admin/** trong SecurityConfig. */
@Controller
@RequestMapping("/admin/ai")
@RequiredArgsConstructor
public class AdminAiController {

    private static final Logger log = LoggerFactory.getLogger(AdminAiController.class);

    private final NoiDungVectorService noiDungVectorService;

    /**
     * Nút "Nạp vector" ở dashboard admin. Nhúng lại toàn bộ sản phẩm đang bán + chính sách: chạy sau khi seed,
     * hoặc khi vector bị lệch. Lỗi (chưa có GEMINI_API_KEY, pgvector tắt) thì báo flash, không làm sập trang.
     */
    @PostMapping("/nap-vector")
    public String napVector(RedirectAttributes ra) {
        try {
            ra.addFlashAttribute("success", "Đã nạp " + noiDungVectorService.napLaiTatCa() + " sản phẩm vào vector store");
        } catch (RuntimeException e) {
            log.error("Khong nap duoc vector", e);
            ra.addFlashAttribute("error", "Không nạp được vector, kiểm tra GEMINI_API_KEY và pgvector");
        }
        return "redirect:/admin";
    }
}
