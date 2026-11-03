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
 * Vector store tren PostgreSQL + pgvector (docker compose). DataSource nay KHONG khai bao lam bean de JPA van dung
 * MySQL. Khong tao schema luc khoi dong va ket noi luc can, nen tat pgvector thi web ban hang van chay.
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
