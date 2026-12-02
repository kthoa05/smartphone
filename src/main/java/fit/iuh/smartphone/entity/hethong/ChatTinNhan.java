package fit.iuh.smartphone.entity.hethong;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.time.Instant;

/** 1 tin nhắn trong phiên chat (MongoDB chat_message). role: user | assistant. */
@Document(collection = "chat_message")
@Getter
@Setter
@NoArgsConstructor
public class ChatTinNhan {

    @Id
    private String id;
    @Field(targetType = FieldType.OBJECT_ID)
    private String sessionId;
    private Long khachHangId;
    private String role;
    private String content;
    private Instant ts;
}
