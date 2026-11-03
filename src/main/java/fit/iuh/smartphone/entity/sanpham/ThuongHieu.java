package fit.iuh.smartphone.entity.sanpham;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Thuong hieu (Apple, Samsung, ...). */
@Entity
@Table(name = "thuong_hieu")
@Getter
@Setter
@NoArgsConstructor
public class ThuongHieu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "ten_thuong_hieu", nullable = false, unique = true, length = 100)
    private String tenThuongHieu;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;
}
