package fit.iuh.smartphone.config.ai;

import org.springframework.jdbc.core.JdbcTemplate;

/** Ket noi pgvector de chay SQL truc tiep. Boc lai de khong dung nham JdbcTemplate cua MySQL. */
public record VectorJdbc(JdbcTemplate jdbc) {
}
