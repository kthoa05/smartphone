package fit.iuh.smartphone.service.khachhang.taikhoan;

import fit.iuh.smartphone.entity.sanpham.DanhMuc;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** Menu cho khach hang: doc truc tiep DB, khong hard-code ma hang/danh muc. */
@Service
@RequiredArgsConstructor
public class CustomerMenuService {

    /** Hang khong hien tren thanh thuong hieu (san pham cua hang van ban binh thuong). Viet thuong. */
    public static final Set<String> HANG_AN_KHOI_MENU = Set.of("anker");
    private final DanhMucRepository danhMucRepository;
    private final ThuongHieuRepository thuongHieuRepository;

    public record DanhMucMenu(Integer id, String ten, int cap) { }
    public record ThuongHieuMenu(String ten, String logoUrl) { }

    @Transactional(readOnly = true)
    public List<DanhMucMenu> danhMucs() {
        var all = danhMucRepository.findAll(Sort.by("id"));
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
            if (!visited.add(d.getId())) continue; // phong tru truong hop du lieu loi tao vong
            if (!d.isHienThi()) continue; // danh muc cha an => cac danh muc con cung khong hien
            result.add(new DanhMucMenu(d.getId(), d.getTenDanhMuc(), cap));
            duyetDanhMuc(children, d.getId(), cap + 1, result, visited);
        }
    }

    @Transactional(readOnly = true)
    public List<ThuongHieuMenu> thuongHieus() {
        return thuongHieuRepository.findAllByOrderByTenThuongHieuAsc().stream()
                .filter(h -> h.getTenThuongHieu() != null
                        && !HANG_AN_KHOI_MENU.contains(h.getTenThuongHieu().trim().toLowerCase(Locale.ROOT)))
                .map(h -> new ThuongHieuMenu(h.getTenThuongHieu(), h.getLogoUrl()))
                .toList();
    }
}