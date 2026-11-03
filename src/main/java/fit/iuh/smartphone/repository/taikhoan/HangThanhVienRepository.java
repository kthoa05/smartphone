package fit.iuh.smartphone.repository.taikhoan;

import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface HangThanhVienRepository extends JpaRepository<HangThanhVien, Integer> {

    /** Hang mac dinh (thap nhat) cho khach moi: thu_tu nho nhat (DONG). */
    Optional<HangThanhVien> findFirstByOrderByThuTuAsc();

    Optional<HangThanhVien> findByMaHang(String maHang);

    List<HangThanhVien> findAllByOrderByThuTuAsc();

    /** Hang ngay tren hang hien tai (de tinh tien do len hang). Rong = dang o hang cao nhat. */
    Optional<HangThanhVien> findFirstByThuTuGreaterThanOrderByThuTuAsc(Integer thuTu);

    /** Hang cao nhat ma tong tien dat nguong toi thieu. */
    Optional<HangThanhVien> findFirstByTongTienToiThieuLessThanEqualOrderByThuTuDesc(BigDecimal tongTien);
    boolean existsByThuTuAndIdNot(Integer thuTu,Integer id);
}
