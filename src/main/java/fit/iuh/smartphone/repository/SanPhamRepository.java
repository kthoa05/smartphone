package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.SanPham;
import fit.iuh.smartphone.entity.TrangThaiSanPham;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SanPhamRepository extends JpaRepository<SanPham, Long> {

    /** San pham theo trang thai, nap san thuong_hieu + danh_muc de hien thi (tranh N+1). */
    @EntityGraph(attributePaths = {"thuongHieu", "danhMuc"})
    Page<SanPham> findByTrangThai(TrangThaiSanPham trangThai, Pageable pageable);

    long countByTrangThai(TrangThaiSanPham trangThai);
}
