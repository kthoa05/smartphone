package fit.iuh.smartphone.repository.taikhoan;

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

    /** Ngay tao cac tai khoan theo vai tro trong khoang [tu, den) -> thong ke khach moi (dac ta 2.4.7). */
    @Query("SELECT t.ngayTao FROM TaiKhoan t WHERE t.vaiTro = :vaiTro AND t.ngayTao >= :tu AND t.ngayTao < :den")
    List<LocalDateTime> ngayTaoTrongKhoang(@Param("vaiTro") VaiTro vaiTro,
                                           @Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);
}
