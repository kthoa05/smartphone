package fit.iuh.smartphone.repository;

import fit.iuh.smartphone.entity.ChiTietDonHang;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ChiTietDonHangRepository extends JpaRepository<ChiTietDonHang, Long> {

    /** Nap chi tiet cho ca 1 trang don trong 1 query (tranh N+1), kem phien ban + san pham. */
    @EntityGraph(attributePaths = {"phienBan", "phienBan.sanPham"})
    List<ChiTietDonHang> findByDonHangIdInOrderByIdAsc(Collection<Long> donHangIds);
}
