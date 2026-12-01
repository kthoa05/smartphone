package fit.iuh.smartphone.service.khachhang.troly;

import fit.iuh.smartphone.repository.hethong.ChatPhienRepository;
import fit.iuh.smartphone.repository.hethong.ChatTinNhanRepository;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.data.redis.core.StringRedisTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TroLyServiceTest {
    @Test void khongCoApiKeyThiTroLyKhongSanSang() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient client = mock(ChatClient.class);
        when(builder.defaultSystem(anyString())).thenReturn(builder);
        when(builder.build()).thenReturn(client);
        var vector = mock(VectorStore.class);
        var sanPham = mock(SanPhamTools.class);
        var taiKhoan = mock(TaiKhoanTools.class);
        var memory = mock(RedisChatMemoryRepository.class);
        var redis = mock(StringRedisTemplate.class);
        var phien = mock(ChatPhienRepository.class);
        var tinNhan = mock(ChatTinNhanRepository.class);
        var service = new TroLyService(builder, vector, sanPham, taiKhoan, memory, redis, phien, tinNhan,
                "chua-cau-hinh", 20, 50);
        assertFalse(service.isSanSang());
    }
}
