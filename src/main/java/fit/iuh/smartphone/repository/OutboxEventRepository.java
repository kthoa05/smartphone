package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.OutboxEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    /** Su kien chua xu ly, tao tu moc :tu tro di, chua vuot so lan thu. */
    @Query("""
            SELECT e.id FROM OutboxEvent e
            WHERE e.ngayXuLy IS NULL AND e.eventType IN :loai AND e.ngayTao >= :tu AND e.soLanThu < :soLanToiDa
            ORDER BY e.id
            """)
    List<Long> timCanGui(@Param("loai") List<String> loai, @Param("tu") LocalDateTime tu,
                         @Param("soLanToiDa") int soLanToiDa, Pageable pageable);
}
