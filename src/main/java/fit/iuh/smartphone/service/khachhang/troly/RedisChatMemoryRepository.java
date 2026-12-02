package fit.iuh.smartphone.service.khachhang.troly;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Bộ nhớ hội thoại ngắn trên Redis (chat:memory:{sessionId}), tự hết hạn. Chỉ giữ tin nhắn user / assistant. */
@Repository
@RequiredArgsConstructor
public class RedisChatMemoryRepository implements ChatMemoryRepository {

    private static final String TIEN_TO = "chat:memory:";
    private static final Duration TTL = Duration.ofHours(2);

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Override
    public List<String> findConversationIds() {
        return List.of();
    }

    @Override
    public List<Message> findByConversationId(String conversationId) {
        var dong = redis.opsForList().range(TIEN_TO + conversationId, 0, -1);
        return dong == null ? List.of() : dong.stream().map(this::docTinNhan).toList();
    }

    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        var khoa = TIEN_TO + conversationId;
        redis.delete(khoa);
        var dong = messages.stream()
                .filter(m -> m.getMessageType() == MessageType.USER || m.getMessageType() == MessageType.ASSISTANT)
                .filter(m -> m.getText() != null && !m.getText().isBlank())
                .map(this::ghiTinNhan).toList();
        if (!dong.isEmpty()) {
            redis.opsForList().rightPushAll(khoa, dong);
            redis.expire(khoa, TTL);
        }
    }

    @Override
    public void deleteByConversationId(String conversationId) {
        redis.delete(TIEN_TO + conversationId);
    }

    private String ghiTinNhan(Message m) {
        try {
            return objectMapper.writeValueAsString(Map.of("role", m.getMessageType().name(), "text", m.getText()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Khong ghi duoc tin nhan chat", e);
        }
    }

    private Message docTinNhan(String json) {
        try {
            var node = objectMapper.readTree(json);
            var text = node.get("text").asText();
            return MessageType.USER.name().equals(node.get("role").asText()) ? new UserMessage(text) : new AssistantMessage(text);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Khong doc duoc tin nhan chat", e);
        }
    }
}
