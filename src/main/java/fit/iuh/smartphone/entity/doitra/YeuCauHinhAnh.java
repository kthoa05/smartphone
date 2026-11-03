package fit.iuh.smartphone.entity.doitra;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Anh / video minh chung cua yeu cau doi tra (bang yeu_cau_hinh_anh). Video nhan biet qua duoi .mp4. */
@Entity
@Table(name = "yeu_cau_hinh_anh")
@Getter
@Setter
@NoArgsConstructor
public class YeuCauHinhAnh {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "yeu_cau_id", nullable = false)
    private Long yeuCauId;

    @Column(name = "url", nullable = false, length = 500)
    private String url;

    @Column(name = "thu_tu", nullable = false)
    private int thuTu;

    public YeuCauHinhAnh(Long yeuCauId, String url, int thuTu) {
        this.yeuCauId = yeuCauId;
        this.url = url;
        this.thuTu = thuTu;
    }

    public boolean laVideo() {
        return url != null && url.toLowerCase().endsWith(".mp4");
    }
}
