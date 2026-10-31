package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.ThongKeNgay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ThongKeNgayRepository extends JpaRepository<ThongKeNgay, LocalDate> {

    List<ThongKeNgay> findByNgayBetweenOrderByNgayAsc(LocalDate tuNgay, LocalDate denNgay);
}
