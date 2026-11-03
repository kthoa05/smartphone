package fit.iuh.smartphone.controller.quantri.matkhau;

import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.quantri.matkhau.AdminPasswordResetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminPasswordResetController {
    private final AdminPasswordResetService service;
    @GetMapping("/quen-mat-khau")
    public String forgot(Model m){m.addAttribute("mailReady",service.emailReady());return "auth/admin-forgot";}
    @PostMapping("/quen-mat-khau")
    public String send(@RequestParam String email,RedirectAttributes ra){
        try{service.request(email);ra.addFlashAttribute("message","Nếu địa chỉ thuộc tài khoản quản trị, hướng dẫn sẽ được gửi vào email (kiểm tra cả Spam).");}
        catch(NghiepVuException e){ra.addFlashAttribute("error",e.getMessage());}
        return "redirect:/admin/quen-mat-khau";
    }
    @GetMapping("/dat-lai-mat-khau")
    public String form(@RequestParam(defaultValue="")String token,Model m){
        m.addAttribute("valid",service.valid(token));m.addAttribute("token",token);return "auth/admin-reset";
    }
    @PostMapping("/dat-lai-mat-khau")
    public String reset(@RequestParam String token,@RequestParam String matKhau,@RequestParam String nhapLai,RedirectAttributes ra){
        try{service.update(token,matKhau,nhapLai);ra.addFlashAttribute("message","Đổi mật khẩu thành công, vui lòng đăng nhập.");return "redirect:/admin/login";}
        catch(NghiepVuException e){ra.addFlashAttribute("error",e.getMessage());return "redirect:/admin/dat-lai-mat-khau?token="+token;}
    }
}
