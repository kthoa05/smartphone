package fit.iuh.smartphone.entity.hethong;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Phien chat cua khach da dang nhap (MongoDB chat_session). Guest khong luu lau dai. */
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
