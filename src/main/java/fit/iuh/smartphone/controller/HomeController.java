package fit.iuh.smartphone.controller;

import fit.iuh.smartphone.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Trang chu / cua hang cho Guest + Customer. */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private static final int PAGE_SIZE = 12;

    private final CatalogService catalogService;

    @GetMapping("/")
    public String home(@RequestParam(defaultValue = "0") int page, Model model) {
        var trang = catalogService.trangSanPhamDangBan(page, PAGE_SIZE);
        model.addAttribute("sanPhams", trang.getContent());
        model.addAttribute("trang", trang);
        model.addAttribute("tongSanPham", catalogService.demSanPhamDangBan());
        return "shop/home";
    }
}
