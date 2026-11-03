package fit.iuh.smartphone.controller.chung;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
/*merge*/
/** Trang 403 (nhan ca GET va POST vi accessDeniedPage forward nguyen method). */
@Controller
public class ErrorPageController {

    @RequestMapping("/403")
    public String accessDenied() {
        return "error/403";
    }
}
