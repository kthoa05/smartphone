package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.KhachHang;
import fit.iuh.smartphone.entity.TaiKhoan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface KhachHangRepository extends JpaRepository<KhachHang, Long> {

    boolean existsByMaKhachHang(String maKhachHang);

    Optional<KhachHang> findByTaiKhoan(TaiKhoan taiKhoan);
}
