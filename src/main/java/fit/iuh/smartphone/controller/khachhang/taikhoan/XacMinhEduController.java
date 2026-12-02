package fit.iuh.smartphone.controller.khachhang.taikhoan;

import fit.iuh.smartphone.controller.chung.IpUtils;
import fit.iuh.smartphone.security.TaiKhoanPrincipal;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.taikhoan.XacMinhEduService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Đăng ký Edu tự động (2 cách): ảnh thẻ sinh viên (AI) hoặc email trường. Quyền CUSTOMER do luật /tai-khoan/**.
 */
@Controller
@RequestMapping("/tai-khoan/uu-dai/edu")
@RequiredArgsConstructor
public class XacMinhEduController {

    private static final Logger log = LoggerFactory.getLogger(XacMinhEduController.class);
    private static final String VE_TRANG = "redirect:/tai-khoan/uu-dai#edu";

    private final XacMinhEduService xacMinhEduService;

    /** Cách 1: ảnh thẻ sinh viên. */
    @PostMapping("/the-sv")
    public String theSinhVien(@AuthenticationPrincipal TaiKhoanPrincipal user, @RequestParam("anh") MultipartFile anh,
                              HttpServletRequest request, RedirectAttributes ra) {
        try {
            xacMinhEduService.xacMinhBangThe(user.getId(), anh, IpUtils.ipKhach(request));
            ra.addFlashAttribute("message", "Xác minh sinh viên thành công! Bạn có thể dùng mã EDU5 khi đặt hàng.");
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            log.error("Loi du lieu khi xac minh the sinh vien", e);
            ra.addFlashAttribute("error", "Hệ thống đang bận, vui lòng thử lại sau");
        }
        return VE_TRANG;
    }

    /** Cách 2, bước 1: gửi liên kết xác minh tới email trường. */
    @PostMapping("/email")
    public String guiEmail(@AuthenticationPrincipal TaiKhoanPrincipal user, @RequestParam String emailTruong,
                           RedirectAttributes ra) {
        try {
            xacMinhEduService.guiLienKetEmail(user.getId(), emailTruong);
            ra.addFlashAttribute("message", "Đã gửi liên kết xác minh tới " + emailTruong.trim()
                    + ". Vui lòng mở email và bấm vào liên kết (có hiệu lực trong thời gian ngắn).");
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            log.error("Loi Redis khi gui email xac minh Edu", e);
            ra.addFlashAttribute("error", "Hệ thống đang bận, vui lòng thử lại sau");
        }
        return VE_TRANG;
    }

    /** Cách 2, bước 2: bấm liên kết trong email (phải đăng nhập đúng tài khoản). */
    @GetMapping("/xac-nhan")
    public String xacNhan(@AuthenticationPrincipal TaiKhoanPrincipal user, @RequestParam String token,
                          HttpServletRequest request, RedirectAttributes ra) {
        try {
            xacMinhEduService.xacNhanEmail(user.getId(), token, IpUtils.ipKhach(request));
            ra.addFlashAttribute("message", "Xác minh email trường thành công! Bạn có thể dùng mã EDU5 khi đặt hàng.");
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            log.error("Loi Redis khi xac nhan email Edu", e);
            ra.addFlashAttribute("error", "Hệ thống đang bận, vui lòng thử lại sau");
        }
        return VE_TRANG;
    }
}
