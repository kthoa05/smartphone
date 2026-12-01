package fit.iuh.smartphone.service.khachhang.troly;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class RedisChatMemoryRepositoryTest {
    @Mock StringRedisTemplate redis;
    @Mock ObjectMapper objectMapper;
    @InjectMocks RedisChatMemoryRepository repository;

    @Test void conversationIdsLuonLayTuMemoryRepositoryKhongScanRedis() {
        assertTrue(repository.findConversationIds().isEmpty());
    }
}
