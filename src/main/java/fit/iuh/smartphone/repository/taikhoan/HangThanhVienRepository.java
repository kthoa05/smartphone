package fit.iuh.smartphone.repository.taikhoan;

import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface HangThanhVienRepository extends JpaRepository<HangThanhVien, Integer> {

    /** Hạng mặc định (thấp nhất) cho khách mới: thu_tu nhỏ nhất (DONG). */
    Optional<HangThanhVien> findFirstByOrderByThuTuAsc();

    Optional<HangThanhVien> findByMaHang(String maHang);

    List<HangThanhVien> findAllByOrderByThuTuAsc();

    /** Hạng ngay trên hạng hiện tại (để tính tiến độ lên hạng). Rỗng = đang ở hạng cao nhất. */
    Optional<HangThanhVien> findFirstByThuTuGreaterThanOrderByThuTuAsc(Integer thuTu);

    /** Hạng cao nhất mà tổng tiền đạt ngưỡng tối thiểu. */
    Optional<HangThanhVien> findFirstByTongTienToiThieuLessThanEqualOrderByThuTuDesc(BigDecimal tongTien);
    boolean existsByThuTuAndIdNot(Integer thuTu,Integer id);
}
