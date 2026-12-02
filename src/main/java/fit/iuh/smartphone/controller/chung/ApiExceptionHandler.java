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
 * Xu ly loi chung cho API JSON (cac @RestController: tro ly AI, tracking, IPN...).
 * Tra cung 1 dang body, dung ma HTTP: 400 du lieu sai, 404 khong tim thay, 409 trung / xung dot, 500 loi he thong.
 * Trang web Thymeleaf (@Controller) khong qua day: van redirect kem thong bao, loi 404/500 hien templates/error/*.html.
 * Controller nao tu bat loi (@ExceptionHandler rieng) thi uu tien handler cua controller do.
 */
@RestControllerAdvice(annotations = RestController.class)
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Body loi thong nhat. "loi" giu cung ten khoa voi ChatController de giao dien doc duoc. */
    public record LoiApi(LocalDateTime thoiDiem, int trangThai, String loi, String duongDan, Map<String, String> chiTiet) {
    }

    /** @Valid tren @RequestBody / @ModelAttribute sai -> 400 kem loi tung truong. */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<LoiApi> duLieuKhongHopLe(BindException e, HttpServletRequest req) {
        var chiTiet = new LinkedHashMap<String, String>();
        e.getFieldErrors().forEach(fe -> chiTiet.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        return tra(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", req, chiTiet);
    }

    /** @NotBlank / @Size... tren tham so method (@Validated) sai -> 400. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<LoiApi> rangBuocSai(ConstraintViolationException e, HttpServletRequest req) {
        var chiTiet = new LinkedHashMap<String, String>();
        e.getConstraintViolations().forEach(v -> chiTiet.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return tra(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", req, chiTiet);
    }

    /** Thieu tham so, sai kieu (vd chu vao o so), JSON hong -> 400. */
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

    /** Vi pham quy tac nghiep vu (het hang, ma giam gia het luot...) -> 400 kem thong bao cho nguoi dung. */
    @ExceptionHandler(NghiepVuException.class)
    public ResponseEntity<LoiApi> nghiepVu(NghiepVuException e, HttpServletRequest req) {
        return tra(HttpStatus.BAD_REQUEST, e.getMessage(), req, null);
    }

    @ExceptionHandler({NoSuchElementException.class, EntityNotFoundException.class})
    public ResponseEntity<LoiApi> khongTimThay(RuntimeException e, HttpServletRequest req) {
        return tra(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu yêu cầu", req, null);
    }

    /** Trung khoa duy nhat / dang duoc tham chieu (vd email da ton tai) -> 409. */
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

    /** Loi khong luong truoc -> 500, ghi log day du nhung khong lo chi tiet ben trong ra client. */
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
