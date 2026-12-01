package fit.iuh.smartphone.repository.taikhoan;

import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface KhachHangRepository extends JpaRepository<KhachHang, Long> {

    boolean existsByMaKhachHang(String maKhachHang);

    /** Email truong da dung xac minh cho tai khoan khac (moi email edu chi gan cho 1 tai khoan). */
    boolean existsByEmailSinhVienIgnoreCaseAndTaiKhoanIdNot(String emailSinhVien, Long taiKhoanId);

    Optional<KhachHang> findByTaiKhoan(TaiKhoan taiKhoan);

    @Query("SELECT k.taiKhoanId FROM KhachHang k")
    List<Long> layTatCaId();
    boolean existsByHangId(Integer id);

    /** So khach theo tung hang, ke ca hang chua co khach (thu tu hang tang dan): [tenHang, soKhach]. */
    @Query("""
            SELECT h.tenHang, COUNT(k) FROM HangThanhVien h LEFT JOIN KhachHang k ON k.hang = h
            GROUP BY h.id, h.tenHang, h.thuTu ORDER BY h.thuTu
            """)
    List<Object[]> demTheoHang();
}
