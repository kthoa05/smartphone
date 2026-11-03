package fit.iuh.smartphone.controller.chung;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.support.RequestContextUtils;

/** Request upload vuot gioi han multipart bi chan TRUOC khi vao controller -> quay lai trang cu kem thong bao. */
@ControllerAdvice
public class UploadExceptionAdvice {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String quaDungLuong(HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request)
                .put("error", "Tệp tải lên quá lớn (ảnh tối đa 10MB, video tối đa 100MB). Vui lòng chọn lại.");
        var uri = request.getRequestURI();
        return "redirect:" + (uri.startsWith("/tai-khoan/") ? uri : "/");
    }
}
