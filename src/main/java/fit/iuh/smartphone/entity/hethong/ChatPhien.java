package fit.iuh.smartphone.entity.hethong;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Phiên chat của khách đã đăng nhập (MongoDB chat_session). Guest không lưu lâu dài. */
@Document(collection = "chat_session")
@Getter
@Setter
@NoArgsConstructor
public class ChatPhien {

    @Id
    private String id;
    private Long khachHangId;
    private String tieuDe;
    private Instant ngayTao;
    private Instant ngayCapNhat;
}
