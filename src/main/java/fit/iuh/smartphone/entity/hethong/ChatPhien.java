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
    private String id;            // ObjectId do MongoDB sinh
    private Long khachHangId;     // = tai_khoan.id bên MariaDB (không có FK thật giữa 2 DB)
    private String tieuDe;        // 60 ký tự đầu câu hỏi đầu tiên
    private Instant ngayTao;
    private Instant ngayCapNhat;  // cập nhật mỗi lần hỏi
}
