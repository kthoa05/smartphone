package fit.iuh.smartphone.service;

import fit.iuh.smartphone.config.UploadConfig;
import fit.iuh.smartphone.entity.DanhGiaMoRong.TepDinhKem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.UUID;

/**
 * Luu / xoa anh-video upload (danh gia, doi tra) tren dia. Loai file xac dinh bang MAGIC BYTES (khong tin duoi file
 * hay Content-Type trinh duyet gui). Ten file luu = UUID ngau nhien, khong dung ten nguoi dung lam duong dan.
 */
@Service
public class LuuTepService {

    private static final Logger log = LoggerFactory.getLogger(LuuTepService.class);

    public enum LoaiTep { ANH_JPG, ANH_PNG, VIDEO_MP4 }

    private final Path thuMucGoc;

    public LuuTepService(@Qualifier("thuMucUpload") Path thuMucGoc) {
        this.thuMucGoc = thuMucGoc;
    }

    /** Nhan dien loai tep theo noi dung. null = khong phai JPG / PNG / MP4. */
    public LoaiTep nhanDien(MultipartFile tep) {
        var dau = new byte[12];
        try (var in = tep.getInputStream()) {
            if (in.readNBytes(dau, 0, dau.length) < dau.length) {
                return null;
            }
        } catch (IOException e) {
            return null;
        }
        if ((dau[0] & 0xFF) == 0xFF && (dau[1] & 0xFF) == 0xD8 && (dau[2] & 0xFF) == 0xFF) {
            return LoaiTep.ANH_JPG;
        }
        if (Arrays.equals(Arrays.copyOf(dau, 8), new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})) {
            return LoaiTep.ANH_PNG;
        }
        if (dau[4] == 'f' && dau[5] == 't' && dau[6] == 'y' && dau[7] == 'p') {
            return LoaiTep.VIDEO_MP4;
        }
        return null;
    }

    /**
     * Kiem tra 1 tep: dung loai + dung dung luong (gioi han do noi goi truyen vao, lay tu config).
     * Tra ve thong bao loi (hien cho khach) hoac null neu hop le.
     */
    public String kiemTra(MultipartFile tep, DataSize anhToiDa, DataSize videoToiDa) {
        var loai = nhanDien(tep);
        var ten = tenHienThi(tep);
        if (loai == null) {
            return "Chỉ chấp nhận JPG/PNG hoặc MP4 (đã từ chối tệp: " + ten + ")";
        }
        if (loai == LoaiTep.VIDEO_MP4 && tep.getSize() > videoToiDa.toBytes()) {
            return "Video vượt quá " + videoToiDa.toMegabytes() + "MB: " + ten;
        }
        if (loai != LoaiTep.VIDEO_MP4 && tep.getSize() > anhToiDa.toBytes()) {
            return "Ảnh vượt quá " + anhToiDa.toMegabytes() + "MB: " + ten;
        }
        return null;
    }

    /** Ghi tep danh gia vao danh-gia/yyyy/MM/ (da kiem tra truoc). */
    public TepDinhKem luu(MultipartFile tep) {
        var homNay = LocalDate.now();
        return luu(tep, Path.of("danh-gia", String.valueOf(homNay.getYear()), String.format("%02d", homNay.getMonthValue())));
    }

    /** Ghi tep vao thu muc con (tuong doi trong thu muc upload), ten = UUID ngau nhien. */
    public TepDinhKem luu(MultipartFile tep, Path thuMucCon) {
        var loai = nhanDien(tep);
        if (loai == null) {
            throw new NghiepVuException("Tệp không hợp lệ: " + tenHienThi(tep));
        }
        var duoi = switch (loai) {
            case ANH_JPG -> ".jpg";
            case ANH_PNG -> ".png";
            case VIDEO_MP4 -> ".mp4";
        };
        var tuongDoi = thuMucCon.resolve(UUID.randomUUID() + duoi);
        var dich = thuMucGoc.resolve(tuongDoi);
        try {
            Files.createDirectories(dich.getParent());
            tep.transferTo(dich);
        } catch (IOException e) {
            throw new UncheckedIOException("Khong ghi duoc tep upload", e);
        }
        var kq = new TepDinhKem();
        kq.setUrl(UploadConfig.URL_PREFIX + tuongDoi.toString().replace('\\', '/'));
        kq.setLoai(loai == LoaiTep.VIDEO_MP4 ? "VIDEO" : "ANH");
        kq.setTenGoc(tenHienThi(tep));
        kq.setKichThuoc(tep.getSize());
        return kq;
    }

    /** Xoa tep theo url /uploads/... (dung khi transaction danh gia rollback). Chi xoa ben trong thu muc upload. */
    public void xoa(String url) {
        if (url == null || !url.startsWith(UploadConfig.URL_PREFIX)) {
            return;
        }
        var duongDan = thuMucGoc.resolve(url.substring(UploadConfig.URL_PREFIX.length())).normalize();
        if (!duongDan.startsWith(thuMucGoc)) {
            return;
        }
        try {
            Files.deleteIfExists(duongDan);
        } catch (IOException e) {
            log.warn("Khong xoa duoc tep {}", duongDan, e);
        }
    }

    /** Ten goc chi de HIEN THI (cat ngan, bo duong dan). */
    public static String tenHienThi(MultipartFile tep) {
        var ten = tep.getOriginalFilename() == null ? "tep" : tep.getOriginalFilename();
        ten = ten.substring(Math.max(ten.lastIndexOf('/'), ten.lastIndexOf('\\')) + 1);
        return ten.length() > 100 ? ten.substring(0, 100) : ten;
    }
}
