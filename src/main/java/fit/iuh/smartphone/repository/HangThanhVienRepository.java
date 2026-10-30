package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.HangThanhVien;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HangThanhVienRepository extends JpaRepository<HangThanhVien, Integer> {

    /** Hang mac dinh (thap nhat) cho khach moi: thu_tu nho nhat (DONG). */
    Optional<HangThanhVien> findFirstByOrderByThuTuAsc();

    Optional<HangThanhVien> findByMaHang(String maHang);

    /** Hang ngay tren hang hien tai (de tinh tien do len hang). Rong = dang o hang cao nhat. */
    Optional<HangThanhVien> findFirstByThuTuGreaterThanOrderByThuTuAsc(Integer thuTu);
}
