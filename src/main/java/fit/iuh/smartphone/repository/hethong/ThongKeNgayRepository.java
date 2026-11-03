package fit.iuh.smartphone.repository.hethong;

import fit.iuh.smartphone.entity.hethong.ThongKeNgay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ThongKeNgayRepository extends JpaRepository<ThongKeNgay, LocalDate> {

    List<ThongKeNgay> findByNgayBetweenOrderByNgayAsc(LocalDate tuNgay, LocalDate denNgay);
}
