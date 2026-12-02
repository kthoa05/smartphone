package fit.iuh.smartphone.dto.khachhang.taikhoan;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Kết quả AI đọc ảnh thẻ sinh viên (JSON do Gemini trả về). Chỉ là DỮ LIỆU ĐỂ ĐỐI CHIẾU: quyết định duyệt / từ chối
 * do XacMinhEduService ra theo các luật ở server, không tin AI tự quyết.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KetQuaTheSinhVien(
        Boolean laTheSinhVien,
        String tenTruong,
        String hoTen,
        String maSoSinhVien,
        Integer namHetHan,
        Boolean nghiNgoGianLan,
        Integer doTinCay,
        String lyDo
) {
}
