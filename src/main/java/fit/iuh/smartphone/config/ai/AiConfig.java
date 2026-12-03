package fit.iuh.smartphone.config.ai;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Vector store trên PostgreSQL + pgvector (docker compose). DataSource này KHÔNG khai báo làm bean để JPA vẫn dùng
 * MySQL. Không tạo schema lúc khởi động và kết nối lúc cần, nên tắt pgvector thì web bán hàng vẫn chạy.
 * <p>
 * Bean EmbeddingModel (Gemini gemini-embedding-001) và ChatClient.Builder (Gemini chat) do starter
 * spring-ai-starter-model-google-genai* tự tạo từ application.properties, ở đây chỉ cấu hình phần pgvector.
 */
@Configuration
public class AiConfig {

    /**
     * Pool kết nối riêng tới Postgres (pgvector). Trả về VectorJdbc chứ không trả DataSource / JdbcTemplate,
     * vì nếu là bean DataSource thì Spring Boot sẽ nhầm nó với DataSource MariaDB của JPA.
     */
    @Bean
    public VectorJdbc vectorJdbc(@Value("${app.ai.vector.url:jdbc:postgresql://localhost:5433/smartphone_ai}") String url,
                                 @Value("${app.ai.vector.username:smartphone}") String username,
                                 @Value("${app.ai.vector.password:dev_only}") String password) {
        var cauHinh = new HikariConfig();
        cauHinh.setJdbcUrl(url);
        cauHinh.setUsername(username);
        cauHinh.setPassword(password);
        cauHinh.setPoolName("pgvector");
        cauHinh.setMaximumPoolSize(3);              // ít truy vấn, 3 kết nối là đủ
        cauHinh.setInitializationFailTimeout(-1);   // khởi động KHÔNG cần Postgres sống, lúc dùng mới kết nối
        cauHinh.setConnectionTimeout(1000);         // Postgres tắt thì lỗi sau 1 giây, trang không bị treo lâu
        return new VectorJdbc(new JdbcTemplate(new HikariDataSource(cauHinh)));
    }

    /**
     * VectorStore của Spring AI. add(Document) tự gọi EmbeddingModel để đổi văn bản thành vector 768 số rồi ghi vào
     * bảng vector_store; similaritySearch(câu hỏi) cũng tự nhúng câu hỏi rồi tìm vector gần nhất.
     */
    @Bean
    public VectorStore vectorStore(EmbeddingModel embeddingModel, VectorJdbc vectorJdbc,
                                   @Value("${app.ai.vector.so-chieu:768}") int soChieu) {
        return PgVectorStore.builder(vectorJdbc.jdbc(), embeddingModel)
                .dimensions(soChieu)                                       // phải khớp cột vector(768) trong pgvector-init.sql
                .distanceType(PgVectorStore.PgDistanceType.COSINE_DISTANCE) // đo độ giống bằng cosine (toán tử <=>)
                .indexType(PgVectorStore.PgIndexType.HNSW)                 // index tìm gần đúng, nhanh
                .initializeSchema(false)                                   // bảng đã tạo sẵn bằng docker/pgvector-init.sql
                .build();
    }
}
