package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.ChiTietDonHang;
import fit.iuh.smartphone.entity.DonHang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChiTietDonHangRepository extends JpaRepository<ChiTietDonHang, Long> {
    List<ChiTietDonHang> findByDonHang(DonHang donHang);
}
