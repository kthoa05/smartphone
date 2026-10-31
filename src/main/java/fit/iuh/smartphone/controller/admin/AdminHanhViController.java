package fit.iuh.smartphone.controller.admin;

import fit.iuh.smartphone.service.ThongKeHanhViService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Thong ke hanh vi khach tu du lieu tracking. */
@Controller
@RequestMapping("/admin/hanh-vi")
@RequiredArgsConstructor
public class AdminHanhViController {

    private final ThongKeHanhViService thongKeHanhViService;

    @GetMapping
    public String trang(Model model) {
        model.addAttribute("tk", thongKeHanhViService.thongKe());
        return "admin/behavior";
    }
}
