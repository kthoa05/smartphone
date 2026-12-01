package fit.iuh.smartphone.service.khachhang.taikhoan;

import com.fasterxml.jackson.databind.ObjectMapper;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.service.chung.LuuTepService;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XacMinhEduServiceTest {
    @Test void tuChoiXacMinhNeuKhachHangKhongTonTai() {
        var khachRepo = mock(KhachHangRepository.class);
        when(khachRepo.findById(55L)).thenReturn(java.util.Optional.empty());
        var service = new XacMinhEduService(khachRepo, mock(StringRedisTemplate.class), mock(JavaMailSender.class),
                mock(SpringTemplateEngine.class), mock(ChatModel.class), new ObjectMapper(), mock(LuuTepService.class),
                mock(ApplicationEventPublisher.class), mock(TransactionTemplate.class), "", "http://localhost", 80, 3, 5, 30, false);
        assertThrows(NghiepVuException.class, () -> service.xacMinhBangThe(55L, null, "127.0.0.1"));
    }
}
