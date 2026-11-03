package fit.iuh.smartphone.repository.danhgia;

import fit.iuh.smartphone.entity.danhgia.DanhGia;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface DanhGiaRepository extends JpaRepository<DanhGia, Long> {
    /** So danh gia dang hien thi theo tung muc sao. */
    interface SaoDem {
        Integer getSao();

        Long getSoLuong();
    }
    @Query("""
            SELECT d.soSao AS sao, COUNT(d) AS soLuong FROM DanhGia d
            WHERE d.sanPhamId = :sanPhamId AND d.hienThi = true
            GROUP BY d.soSao
            """)
    List<SaoDem> demTheoSao(@Param("sanPhamId") Long sanPhamId);

    /** Danh gia moi nhat cua san pham (loc theo so sao neu sao != null), nap san ten khach. */
    @EntityGraph(attributePaths = {"khachHang", "khachHang.taiKhoan"})
    @Query("""
            SELECT d FROM DanhGia d
            WHERE d.sanPhamId = :sanPhamId AND d.hienThi = true
              AND (:sao IS NULL OR d.soSao = :sao)
            ORDER BY d.ngayTao DESC, d.id DESC
            """)
    List<DanhGia> timTheoSanPham(@Param("sanPhamId") Long sanPhamId, @Param("sao") Integer sao, Pageable pageable);

    @Query("SELECT AVG(d.soSao) FROM DanhGia d WHERE d.sanPhamId = :sanPhamId AND d.hienThi = true")
    Double diemTrungBinh(@Param("sanPhamId") Long sanPhamId);

    long countBySanPhamIdAndHienThiTrue(Long sanPhamId);
    /** Danh gia cua cac dong don (de biet dong nao da danh gia). */
    List<DanhGia> findByChiTietDonHangIdIn(Collection<Long> chiTietDonHangIds);

    List<DanhGia> findByIdInOrderByIdAsc(Collection<Long> ids);
}
