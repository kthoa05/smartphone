package fit.iuh.smartphone.repository.taikhoan;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TaiKhoanRepository extends JpaRepository<TaiKhoan, Long> {

    Optional<TaiKhoan> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsBySoDienThoai(String soDienThoai);

    /** SDT da thuoc tai khoan KHAC (dung khi sua ho so). */
    boolean existsBySoDienThoaiAndIdNot(String soDienThoai, Long id);

    long countByVaiTro(VaiTro vaiTro);

    /**
     * Danh sach tai khoan cho admin (dac ta 2.4.2): tim theo email / ho ten / SDT, loc vai tro, trang thai, hang.
     * q rong = khong loc. Loc trong CSDL + phan trang, khong tai ca bang.
     */
    @Query("""
            SELECT t FROM TaiKhoan t
            WHERE (:q = '' OR LOWER(t.email) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(t.hoTen) LIKE LOWER(CONCAT('%', :q, '%')) OR t.soDienThoai LIKE CONCAT('%', :q, '%'))
              AND (:vaiTro IS NULL OR t.vaiTro = :vaiTro)
              AND (:trangThai IS NULL OR t.trangThai = :trangThai)
              AND (:hangId IS NULL OR EXISTS (SELECT 1 FROM KhachHang k WHERE k.taiKhoanId = t.id AND k.hang.id = :hangId))
            """)
    Page<TaiKhoan> timChoAdmin(@Param("q") String q, @Param("vaiTro") VaiTro vaiTro,
                               @Param("trangThai") TrangThaiTaiKhoan trangThai, @Param("hangId") Integer hangId,
                               Pageable pageable);

    /** Ngay tao cac tai khoan theo vai tro trong khoang [tu, den) -> thong ke khach moi (dac ta 2.4.7). */
    @Query("SELECT t.ngayTao FROM TaiKhoan t WHERE t.vaiTro = :vaiTro AND t.ngayTao >= :tu AND t.ngayTao < :den")
    List<LocalDateTime> ngayTaoTrongKhoang(@Param("vaiTro") VaiTro vaiTro,
                                           @Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);
}
