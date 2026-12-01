package fit.iuh.smartphone.controller.chung;

import fit.iuh.smartphone.service.chung.NghiepVuException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.NoSuchElementException;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Kiem tra @RestControllerAdvice tra dung ma HTTP + body loi thong nhat cho API JSON. */
class ApiExceptionHandlerTest {

    MockMvc mvc;

    record SanPhamMoi(@NotBlank(message = "Vui lòng nhập tên") String ten,
                      @Size(max = 5, message = "Mã tối đa 5 ký tự") String ma) {
    }

    @RestController
    static class ApiGiaLap {
        @PostMapping("/api/san-pham")
        String tao(@Valid @RequestBody SanPhamMoi body) {
            return "ok";
        }

        @GetMapping("/api/loi")
        String loi(@RequestParam String loai, @RequestParam(required = false) Integer so) {
            switch (loai) {
                case "nghiep-vu" -> throw new NghiepVuException("Sản phẩm đã hết hàng");
                case "khong-thay" -> throw new NoSuchElementException();
                case "trung" -> throw new DataIntegrityViolationException("Duplicate entry 'a@b.vn'");
                case "he-thong" -> throw new IllegalStateException("NullPointer o dong 42");
                default -> {
                    return "ok";
                }
            }
        }
    }

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new ApiGiaLap()).setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @Test
    @DisplayName("@Valid body sai -> 400, liệt kê lỗi từng trường")
    void validation400() throws Exception {
        mvc.perform(post("/api/san-pham").contentType(MediaType.APPLICATION_JSON).content("{\"ten\":\"\",\"ma\":\"QUA-DAI\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.trangThai").value(400))
                .andExpect(jsonPath("$.chiTiet.ten").value("Vui lòng nhập tên"))
                .andExpect(jsonPath("$.chiTiet.ma").value("Mã tối đa 5 ký tự"))
                .andExpect(jsonPath("$.duongDan").value("/api/san-pham"));
    }

    @Test
    @DisplayName("JSON hỏng -> 400")
    void jsonHong400() throws Exception {
        mvc.perform(post("/api/san-pham").contentType(MediaType.APPLICATION_JSON).content("{ten:"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi").value("Nội dung yêu cầu không đọc được"));
    }

    @Test
    @DisplayName("Thiếu tham số / sai kiểu -> 400 nêu rõ tham số")
    void thamSoSai400() throws Exception {
        mvc.perform(get("/api/loi"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi").value("Thiếu tham số loai"));
        mvc.perform(get("/api/loi").param("loai", "x").param("so", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi").value("Tham số so sai định dạng"));
    }

    @Test
    @DisplayName("Lỗi nghiệp vụ -> 400 kèm thông báo cho người dùng")
    void nghiepVu400() throws Exception {
        mvc.perform(get("/api/loi").param("loai", "nghiep-vu"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi").value("Sản phẩm đã hết hàng"));
    }

    @Test
    @DisplayName("Không tìm thấy -> 404")
    void khongTimThay404() throws Exception {
        mvc.perform(get("/api/loi").param("loai", "khong-thay"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Trùng dữ liệu -> 409, không lộ câu lỗi SQL")
    void trung409() throws Exception {
        mvc.perform(get("/api/loi").param("loai", "trung"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.loi").value("Dữ liệu bị trùng hoặc đang được sử dụng"));
    }

    @Test
    @DisplayName("Sai phương thức HTTP -> 405")
    void saiPhuongThuc405() throws Exception {
        mvc.perform(post("/api/loi").param("loai", "x"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    @DisplayName("Lỗi không lường trước -> 500, không trả chi tiết nội bộ")
    void heThong500() throws Exception {
        mvc.perform(get("/api/loi").param("loai", "he-thong"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.loi").value("Hệ thống đang gặp sự cố, vui lòng thử lại sau"));
    }
}
