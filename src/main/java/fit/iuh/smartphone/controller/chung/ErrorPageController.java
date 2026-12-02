package fit.iuh.smartphone.controller.chung;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
/*gộp*/
/** Trang 403 (nhận cả GET và POST vì accessDeniedPage forward nguyên method). */
@Controller
public class ErrorPageController {

    @RequestMapping("/403")
    public String accessDenied() {
        return "error/403";
    }
}
