package fit.iuh.smartphone.dto.khachhang.taikhoan;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Ket qua AI doc anh the sinh vien (JSON do Gemini tra ve). Chi la DU LIEU DE DOI CHIEU: quyet dinh duyet / tu choi
 * do XacMinhEduService ra theo cac luat o server, khong tin AI tu quyet.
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
