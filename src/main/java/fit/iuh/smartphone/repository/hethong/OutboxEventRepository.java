package fit.iuh.smartphone.repository.hethong;

import fit.iuh.smartphone.entity.hethong.OutboxEvent;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    /** Sự kiện chưa xử lý, tạo từ mốc :tu trở đi, chưa vượt số lần thử. */
    @Query("""
            SELECT e.id FROM OutboxEvent e
            WHERE e.ngayXuLy IS NULL AND e.eventType IN :loai AND e.ngayTao >= :tu AND e.soLanThu < :soLanToiDa
            ORDER BY e.id
            """)
    List<Long> timCanGui(@Param("loai") List<String> loai, @Param("tu") LocalDateTime tu,
                         @Param("soLanToiDa") int soLanToiDa, Pageable pageable);

    /** Khóa dòng để listener gửi ngay và job không cùng gửi 1 sự kiện 2 lần. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM OutboxEvent e WHERE e.id = :id")
    Optional<OutboxEvent> khoaTheoId(@Param("id") Long id);
}
