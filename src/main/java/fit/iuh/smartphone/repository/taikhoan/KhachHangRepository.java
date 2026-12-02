package fit.iuh.smartphone.repository.taikhoan;

import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface KhachHangRepository extends JpaRepository<KhachHang, Long> {

    boolean existsByMaKhachHang(String maKhachHang);

    /** Email trường đã dùng xác minh cho tài khoản khác (mỗi email edu chỉ gắn cho 1 tài khoản). */
    boolean existsByEmailSinhVienIgnoreCaseAndTaiKhoanIdNot(String emailSinhVien, Long taiKhoanId);

    Optional<KhachHang> findByTaiKhoan(TaiKhoan taiKhoan);

    @Query("SELECT k.taiKhoanId FROM KhachHang k")
    List<Long> layTatCaId();
    boolean existsByHangId(Integer id);

    /** Số khách theo từng hạng, kể cả hạng chưa có khách (thứ tự hạng tăng dần): [tenHang, soKhach]. */
    @Query("""
            SELECT h.tenHang, COUNT(k) FROM HangThanhVien h LEFT JOIN KhachHang k ON k.hang = h
            GROUP BY h.id, h.tenHang, h.thuTu ORDER BY h.thuTu
            """)
    List<Object[]> demTheoHang();
}
