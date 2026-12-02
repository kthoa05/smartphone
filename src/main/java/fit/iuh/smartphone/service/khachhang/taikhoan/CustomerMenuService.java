package fit.iuh.smartphone.service.khachhang.taikhoan;

import fit.iuh.smartphone.entity.sanpham.DanhMuc;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Menu danh mục cho navbar khách hàng: đọc trực tiếp DB, không hard-code danh mục.
 * Lọc theo hãng không nằm ở navbar mà ở bộ lọc trang sản phẩm (CatalogService).
 */
@Service
@RequiredArgsConstructor
public class CustomerMenuService {

    private final DanhMucRepository danhMucRepository;

    public record DanhMucMenu(Integer id, String ten, int cap) { }

    /** Sắp theo tên (collation CSDL, không phân biệt hoa thường) để các dòng cùng hãng đứng cạnh nhau: Galaxy A, Galaxy S, Galaxy Z. */
    static final Sort THU_TU_DANH_MUC = Sort.by("tenDanhMuc").and(Sort.by("id"));

    @Transactional(readOnly = true)
    public List<DanhMucMenu> danhMucs() {
        var all = danhMucRepository.findAll(THU_TU_DANH_MUC);
        Map<Integer, List<DanhMuc>> children = new HashMap<>();
        for (var d : all) {
            Integer chaId = d.getDanhMucCha() == null ? null : d.getDanhMucCha().getId();
            children.computeIfAbsent(chaId, ignored -> new ArrayList<>()).add(d);
        }
        var result = new ArrayList<DanhMucMenu>();
        var visited = new HashSet<Integer>();
        duyetDanhMuc(children, null, 0, result, visited);
        return result;
    }

    private void duyetDanhMuc(Map<Integer, List<DanhMuc>> children, Integer chaId, int cap,
                              List<DanhMucMenu> result, Set<Integer> visited) {
        for (var d : children.getOrDefault(chaId, List.of())) {
            if (!visited.add(d.getId())) continue; // phòng trừ trường hợp dữ liệu lỗi tạo vòng
            if (!d.isHienThi()) continue; // danh mục cha ẩn => các danh mục con cũng không hiện
            result.add(new DanhMucMenu(d.getId(), d.getTenDanhMuc(), cap));
            duyetDanhMuc(children, d.getId(), cap + 1, result, visited);
        }
    }
}