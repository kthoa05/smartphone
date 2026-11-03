package fit.iuh.smartphone.config.tep;

import jakarta.servlet.MultipartConfigElement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.MultipartConfigFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/**
 * Upload anh/video (danh gia, doi tra): luu o dia (app.upload.dir, mac dinh ./uploads), phuc vu tai /uploads/**
 * (kem anh seed trong classpath:/static/uploads, vd /uploads/doi-tra/YC.../1.jpg cua du lieu mau).
 * Gioi han multipart lay theo app.danh-gia.* va app.doi-tra.*: 1 file <= tep lon nhat duoc phep;
 * ca request du cho form lon nhat (danh gia 4 san pham x (anh + video)).
 */
@Configuration
public class UploadConfig implements WebMvcConfigurer {

    public static final String URL_PREFIX = "/uploads/";

    private final Path thuMucGoc;

    public UploadConfig(@Value("${app.upload.dir:uploads}") String thuMuc) {
        this.thuMucGoc = Path.of(thuMuc).toAbsolutePath().normalize();
    }

    @Bean
    public Path thuMucUpload() {
        return thuMucGoc;
    }

    @Bean
    public MultipartConfigElement multipartConfigElement(DanhGiaProperties danhGia, DoiTraProperties doiTra) {
        var motFile = Math.max(Math.max(danhGia.getAnhToiDa().toBytes(), danhGia.getVideoToiDa().toBytes()),
                Math.max(doiTra.getAnhToiDa().toBytes(), doiTra.getVideoToiDa().toBytes()));
        var danhGiaMotSanPham = danhGia.getSoAnhToiDa() * danhGia.getAnhToiDa().toBytes()
                + danhGia.getSoVideoToiDa() * danhGia.getVideoToiDa().toBytes();
        var doiTra1Yeucau = doiTra.getSoAnhToiDa() * doiTra.getAnhToiDa().toBytes() + doiTra.getVideoToiDa().toBytes();
        var factory = new MultipartConfigFactory();
        factory.setMaxFileSize(DataSize.ofBytes(motFile));
        // Admin sản phẩm hỗ trợ tối đa 12 ảnh, 10MB/ảnh trong cùng một yêu cầu.
        var adminNhieuAnh = 12L * DataSize.ofMegabytes(10).toBytes();
        factory.setMaxRequestSize(DataSize.ofBytes(Math.max(Math.max(4 * danhGiaMotSanPham, doiTra1Yeucau), adminNhieuAnh) + DataSize.ofMegabytes(1).toBytes()));
        factory.setFileSizeThreshold(DataSize.ofMegabytes(2));
        return factory.createMultipartConfig();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Tim tep tren dia (file khach upload) truoc, roi den anh seed dong goi san trong static/uploads
        registry.addResourceHandler(URL_PREFIX + "**")
                .addResourceLocations(thuMucGoc.toUri().toString(), "classpath:/static/uploads/");
    }
}
