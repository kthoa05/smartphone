package fit.iuh.smartphone.controller.chung;

import fit.iuh.smartphone.service.chung.NghiepVuException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Xử lý lỗi chung cho API JSON (các @RestController: trợ lý AI, tracking, IPN...).
 * Trả cùng 1 dạng body, đúng mã HTTP: 400 dữ liệu sai, 404 không tìm thấy, 409 trùng / xung đột, 500 lỗi hệ thống.
 * Trang web Thymeleaf (@Controller) không qua đây: vẫn redirect kèm thông báo, lỗi 404/500 hiện templates/error/*.html.
 * Controller nào tự bắt lỗi (@ExceptionHandler riêng) thì ưu tiên handler của controller đó.
 */
@RestControllerAdvice(annotations = RestController.class)
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Body lỗi thống nhất. "loi" giữ cùng tên khóa với ChatController để giao diện đọc được. */
    public record LoiApi(LocalDateTime thoiDiem, int trangThai, String loi, String duongDan, Map<String, String> chiTiet) {
    }

    /** @Valid trên @RequestBody / @ModelAttribute sai -> 400 kèm lỗi từng trường. */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<LoiApi> duLieuKhongHopLe(BindException e, HttpServletRequest req) {
        var chiTiet = new LinkedHashMap<String, String>();
        e.getFieldErrors().forEach(fe -> chiTiet.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        return tra(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", req, chiTiet);
    }

    /** @NotBlank / @Size... trên tham số method (@Validated) sai -> 400. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<LoiApi> rangBuocSai(ConstraintViolationException e, HttpServletRequest req) {
        var chiTiet = new LinkedHashMap<String, String>();
        e.getConstraintViolations().forEach(v -> chiTiet.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return tra(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", req, chiTiet);
    }

    /** Thiếu tham số, sai kiểu (vd chữ vào ô số), JSON hỏng -> 400. */
    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class})
    public ResponseEntity<LoiApi> yeuCauSai(Exception e, HttpServletRequest req) {
        String thongBao;
        if (e instanceof MissingServletRequestParameterException m) {
            thongBao = "Thiếu tham số " + m.getParameterName();
        } else if (e instanceof MethodArgumentTypeMismatchException m) {
            thongBao = "Tham số " + m.getName() + " sai định dạng";
        } else {
            thongBao = "Nội dung yêu cầu không đọc được";
        }
        return tra(HttpStatus.BAD_REQUEST, thongBao, req, null);
    }

    /** Vi phạm quy tắc nghiệp vụ (hết hàng, mã giảm giá hết lượt...) -> 400 kèm thông báo cho người dùng. */
    @ExceptionHandler(NghiepVuException.class)
    public ResponseEntity<LoiApi> nghiepVu(NghiepVuException e, HttpServletRequest req) {
        return tra(HttpStatus.BAD_REQUEST, e.getMessage(), req, null);
    }

    @ExceptionHandler({NoSuchElementException.class, EntityNotFoundException.class})
    public ResponseEntity<LoiApi> khongTimThay(RuntimeException e, HttpServletRequest req) {
        return tra(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu yêu cầu", req, null);
    }

    /** Trùng khóa duy nhất / đang được tham chiếu (vd email đã tồn tại) -> 409. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<LoiApi> xungDot(DataIntegrityViolationException e, HttpServletRequest req) {
        return tra(HttpStatus.CONFLICT, "Dữ liệu bị trùng hoặc đang được sử dụng", req, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<LoiApi> saiPhuongThuc(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        return tra(HttpStatus.METHOD_NOT_ALLOWED, "Phương thức " + e.getMethod() + " không được hỗ trợ", req, null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<LoiApi> coSanMa(ResponseStatusException e, HttpServletRequest req) {
        var status = HttpStatus.valueOf(e.getStatusCode().value());
        return tra(status, e.getReason() != null ? e.getReason() : status.getReasonPhrase(), req, null);
    }

    /** Lỗi không lường trước -> 500, ghi log đầy đủ nhưng không lộ chi tiết bên trong ra client. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<LoiApi> loiHeThong(Exception e, HttpServletRequest req) {
        log.error("Loi khong xu ly duoc tai {} {}", req.getMethod(), req.getRequestURI(), e);
        return tra(HttpStatus.INTERNAL_SERVER_ERROR, "Hệ thống đang gặp sự cố, vui lòng thử lại sau", req, null);
    }

    private static ResponseEntity<LoiApi> tra(HttpStatus status, String thongBao, HttpServletRequest req,
                                              Map<String, String> chiTiet) {
        return ResponseEntity.status(status)
                .body(new LoiApi(LocalDateTime.now(), status.value(), thongBao, req.getRequestURI(),
                        chiTiet == null || chiTiet.isEmpty() ? null : chiTiet));
    }
}
