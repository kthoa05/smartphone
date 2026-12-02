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
 */
@Configuration
public class AiConfig {

    @Bean
    public VectorJdbc vectorJdbc(@Value("${app.ai.vector.url:jdbc:postgresql://localhost:5433/smartphone_ai}") String url,
                                 @Value("${app.ai.vector.username:smartphone}") String username,
                                 @Value("${app.ai.vector.password:dev_only}") String password) {
        var cauHinh = new HikariConfig();
        cauHinh.setJdbcUrl(url);
        cauHinh.setUsername(username);
        cauHinh.setPassword(password);
        cauHinh.setPoolName("pgvector");
        cauHinh.setMaximumPoolSize(3);
        cauHinh.setInitializationFailTimeout(-1);
        cauHinh.setConnectionTimeout(1000);
        return new VectorJdbc(new JdbcTemplate(new HikariDataSource(cauHinh)));
    }

    @Bean
    public VectorStore vectorStore(EmbeddingModel embeddingModel, VectorJdbc vectorJdbc,
                                   @Value("${app.ai.vector.so-chieu:768}") int soChieu) {
        return PgVectorStore.builder(vectorJdbc.jdbc(), embeddingModel)
                .dimensions(soChieu)
                .distanceType(PgVectorStore.PgDistanceType.COSINE_DISTANCE)
                .indexType(PgVectorStore.PgIndexType.HNSW)
                .initializeSchema(false)
                .build();
    }
}
