package fit.iuh.smartphone.entity.hethong;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** 1 su kien hanh vi (MongoDB user_event), tu xoa sau 90 ngay. Khong luu email, SDT, IP hay noi dung o nhap. */
@Document(collection = "user_event")
@Getter
@Setter
@NoArgsConstructor
public class SuKienNguoiDung {

    @Id
    private String id;
    private String loai;
    private Long sanPhamId;
    private String tuKhoa;
    private Integer giay;
    private Long khachHangId;
    private String sessionId;
    private Instant ts;
}
