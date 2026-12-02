package fit.iuh.smartphone.repository.sanpham;

import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SanPhamRepository extends JpaRepository<SanPham, Long> {

    /** Sản phẩm theo trạng thái, nạp sẵn thuong_hieu + danh_muc để hiển thị (tránh N+1). */
    @EntityGraph(attributePaths = {"thuongHieu", "danhMuc"})
    Page<SanPham> findByTrangThai(TrangThaiSanPham trangThai, Pageable pageable);

    long countByTrangThai(TrangThaiSanPham trangThai);
    @EntityGraph(attributePaths = {"thuongHieu", "danhMuc"})
    Optional<SanPham> findByIdAndTrangThai(Long id, TrangThaiSanPham trangThai);

    @EntityGraph(attributePaths = {"thuongHieu", "danhMuc"})
    List<SanPham> findByIdInAndTrangThai(Collection<Long> ids, TrangThaiSanPham trangThai);

    @EntityGraph(attributePaths = {"thuongHieu", "danhMuc"})
    List<SanPham> findByTrangThaiAndDanhMucIdAndIdNot(TrangThaiSanPham trangThai, Integer danhMucId, Long id);
    /** Tính lại điểm TB + số đánh giá (chỉ tính đánh giá đang hiển thị) sau khi có đánh giá mới / bị ẩn. */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            UPDATE san_pham sp SET
              sp.so_danh_gia = (SELECT COUNT(*) FROM danh_gia d WHERE d.san_pham_id = sp.id AND d.hien_thi = 1),
              sp.diem_danh_gia_tb = COALESCE((SELECT ROUND(AVG(d.so_sao), 2) FROM danh_gia d
                                              WHERE d.san_pham_id = sp.id AND d.hien_thi = 1), 0)
            WHERE sp.id IN (:ids)
            """, nativeQuery = true)
    int tinhLaiDiemDanhGia(@Param("ids") Collection<Long> sanPhamIds);
    @EntityGraph(attributePaths = {"thuongHieu", "danhMuc"})
    List<SanPham> findAllByTrangThai(TrangThaiSanPham trangThai);

    /** Tên các hãng có ít nhất 1 sản phẩm (mọi trạng thái). Chỉ lấy tên, không tải cả bảng san_pham. */
    @Query("SELECT DISTINCT sp.thuongHieu.tenThuongHieu FROM SanPham sp")
    List<String> timTenHangCoSanPham();

    boolean existsByDanhMucId(Integer id);
    boolean existsByThuongHieuId(Integer id);
    boolean existsByMaSanPhamAndIdNot(String ma, Long id);
}
