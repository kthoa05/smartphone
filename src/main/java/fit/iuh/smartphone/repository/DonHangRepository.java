package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.DonHang;
import fit.iuh.smartphone.entity.KhachHang;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DonHangRepository extends JpaRepository<DonHang, Long> {
    Optional<DonHang> findByMaDonHang(String maDonHang);
    Page<DonHang> findByKhachHang(KhachHang khachHang, Pageable pageable);
}
