package fit.iuh.smartphone.config.ai;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Kết nối pgvector để chạy SQL trực tiếp. Bọc lại để không dùng nhầm JdbcTemplate của MySQL.
 * Dùng ở AiConfig (tạo PgVectorStore) và GoiYSanPhamService (SQL gợi ý sản phẩm bằng toán tử {@code <=>}).
 */
public record VectorJdbc(JdbcTemplate jdbc) {
}
