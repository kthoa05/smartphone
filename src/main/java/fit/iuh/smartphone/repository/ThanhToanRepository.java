package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.DonHang;
import fit.iuh.smartphone.entity.ThanhToan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ThanhToanRepository extends JpaRepository<ThanhToan, Long> {
    Optional<ThanhToan> findByDonHang(DonHang donHang);
}
