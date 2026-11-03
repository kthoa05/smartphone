package fit.iuh.smartphone.service.chung;

import fit.iuh.smartphone.config.tep.UploadConfig;
import fit.iuh.smartphone.entity.danhgia.DanhGiaMoRong.TepDinhKem;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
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
import java.util.regex.Pattern;

/**
 * Luu / xoa anh-video upload (danh gia, doi tra): len Cloudinary khi co bien CLOUDINARY_URL, khong co thi ghi dia.
 * Tep cu da nam tren dia van xem duoc qua /uploads/**. Loai file xac dinh bang MAGIC BYTES (khong tin duoi file
 * hay Content-Type trinh duyet gui). Ten file luu = UUID ngau nhien, khong dung ten nguoi dung lam duong dan.
 */
@Service
public class LuuTepService {

    private static final Logger log = LoggerFactory.getLogger(LuuTepService.class);

    public enum LoaiTep { ANH_JPG, ANH_PNG, VIDEO_MP4 }

    /** Tach resource_type + public_id tu URL Cloudinary de xoa tep. */
    private static final Pattern URL_CLOUDINARY = Pattern.compile("/(image|video)/upload/(?:v\\d+/)?(.+)\\.\\w+$");
    private static final String THU_MUC_CLOUDINARY = "smartphone";

    private final Path thuMucGoc;
    /** null = chua cau hinh key -> ghi dia. */
    private final Cloudinary cloudinary;

    public LuuTepService(@Qualifier("thuMucUpload") Path thuMucGoc, @Value("${CLOUDINARY_URL:}") String cloudinaryUrl) {
        this.thuMucGoc = thuMucGoc;
        this.cloudinary = cloudinaryUrl.isBlank() ? null : new Cloudinary(cloudinaryUrl);
        if (cloudinary == null) {
            log.warn("Chua dat CLOUDINARY_URL: tep upload se ghi vao dia {}", thuMucGoc);
        }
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
        var kq = new TepDinhKem();
        kq.setUrl(cloudinary != null ? taiLenCloudinary(tep, loai, thuMucCon) : ghiDia(tep, loai, thuMucCon));
        kq.setLoai(loai == LoaiTep.VIDEO_MP4 ? "VIDEO" : "ANH");
        kq.setTenGoc(tenHienThi(tep));
        kq.setKichThuoc(tep.getSize());
        return kq;
    }

    private String taiLenCloudinary(MultipartFile tep, LoaiTep loai, Path thuMucCon) {
        var loaiTaiNguyen = loai == LoaiTep.VIDEO_MP4 ? "video" : "image";
        var thuMuc = THU_MUC_CLOUDINARY + "/" + thuMucCon.toString().replace('\\', '/');
        try {
            var kq = cloudinary.uploader().upload(tep.getBytes(), ObjectUtils.asMap("folder", thuMuc, "resource_type", loaiTaiNguyen));
            return (String) kq.get("secure_url");
        } catch (IOException | RuntimeException e) {
            log.error("Khong tai duoc tep len Cloudinary: {}", tenHienThi(tep), e);
            throw new NghiepVuException("Không tải được tệp " + tenHienThi(tep) + ", vui lòng thử lại");
        }
    }

    private String ghiDia(MultipartFile tep, LoaiTep loai, Path thuMucCon) {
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
        return UploadConfig.URL_PREFIX + tuongDoi.toString().replace('\\', '/');
    }

    private void xoaTrenCloudinary(String url) {
        var khop = URL_CLOUDINARY.matcher(url);
        if (cloudinary == null || !khop.find()) {
            return;
        }
        try {
            cloudinary.uploader().destroy(khop.group(2), ObjectUtils.asMap("resource_type", khop.group(1), "invalidate", true));
        } catch (IOException | RuntimeException e) {
            log.warn("Khong xoa duoc tep Cloudinary {}", url, e);
        }
    }

    /** Xoa tep theo url Cloudinary hoac /uploads/... (dung khi transaction rollback). Chi xoa ben trong thu muc upload. */
    public void xoa(String url) {
        if (url == null) {
            return;
        }
        if (!url.startsWith(UploadConfig.URL_PREFIX)) {
            xoaTrenCloudinary(url);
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
