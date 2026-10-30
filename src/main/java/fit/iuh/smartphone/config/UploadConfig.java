package fit.iuh.smartphone.config;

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
 * Upload anh/video danh gia: luu o dia (app.upload.dir, mac dinh ./uploads), phuc vu tai /uploads/**.
 * Gioi han multipart lay theo app.danh-gia.*: 1 file <= video-toi-da; ca request du cho
 * 4 san pham x (so-anh-toi-da x anh-toi-da + so-video-toi-da x video-toi-da).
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
    public MultipartConfigElement multipartConfigElement(DanhGiaProperties props) {
        var motFile = Math.max(props.getAnhToiDa().toBytes(), props.getVideoToiDa().toBytes());
        var motSanPham = props.getSoAnhToiDa() * props.getAnhToiDa().toBytes()
                + props.getSoVideoToiDa() * props.getVideoToiDa().toBytes();
        var factory = new MultipartConfigFactory();
        factory.setMaxFileSize(DataSize.ofBytes(motFile));
        factory.setMaxRequestSize(DataSize.ofBytes(4 * motSanPham + DataSize.ofMegabytes(1).toBytes()));
        factory.setFileSizeThreshold(DataSize.ofMegabytes(2));
        return factory.createMultipartConfig();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler(URL_PREFIX + "**")
                .addResourceLocations(thuMucGoc.toUri().toString());
    }
}
