package fit.iuh.smartphone.service;

import fit.iuh.smartphone.dto.SanPhamCardView;
import fit.iuh.smartphone.entity.SanPham;
import fit.iuh.smartphone.entity.TrangThaiSanPham;
import fit.iuh.smartphone.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gop du lieu san pham cho trang khach (home / danh sach):
 * MariaDB (san_pham + gia/ton tu phien_ban) + MongoDB (anh dai dien).
 * Day la tang gop du lieu nhieu DB (dac ta muc 3 Spring Boot).
 */
@Service
@RequiredArgsConstructor
public class CatalogService {

    private final SanPhamRepository sanPhamRepository;
    private final PhienBanSanPhamRepository phienBanSanPhamRepository;
    private final SanPhamNoiDungRepository sanPhamNoiDungRepository;

    /** Mot trang san pham DANG_BAN, kem gia co ban + anh, san sang hien thi. */
    public Page<SanPhamCardView> trangSanPhamDangBan(int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), size, Sort.by("id").ascending());
        Page<SanPham> trang = sanPhamRepository.findByTrangThai(TrangThaiSanPham.DANG_BAN, pageable);

        var ids = trang.getContent().stream().map(SanPham::getId).toList();
        if (ids.isEmpty()) {
            return trang.map(sp -> toCard(sp, null, null, null, 0L));
        }

        // Gia co ban (min) + tong ton theo san pham
        Map<Long, GiaCoBanProjection> giaMap = new HashMap<>();
        for (GiaCoBanProjection g : phienBanSanPhamRepository.timGiaCoBan(ids)) {
            giaMap.put(g.getSanPhamId(), g);
        }

        // Anh dai dien tu MongoDB
        Map<Long, String> anhMap = new HashMap<>();
        sanPhamNoiDungRepository.findBySanPhamIdIn(ids)
                .forEach(nd -> anhMap.put(nd.getSanPhamId(), nd.anhDaiDien()));

        return trang.map(sp -> {
            var g = giaMap.get(sp.getId());
            BigDecimal giaMin = g != null ? g.getGiaMin() : null;
            BigDecimal giaBanMin = g != null ? g.getGiaBanMin() : null;
            long tongTon = (g != null && g.getTongTon() != null) ? g.getTongTon() : 0L;
            return toCard(sp, giaMin, giaBanMin, anhMap.get(sp.getId()), tongTon);
        });
    }

    private SanPhamCardView toCard(SanPham sp, BigDecimal giaMin, BigDecimal giaBanMin,
                                   String anh, long tongTon) {
        return new SanPhamCardView(
                sp.getId(),
                sp.getMaSanPham(),
                sp.getTenSanPham(),
                sp.getThuongHieu() != null ? sp.getThuongHieu().getTenThuongHieu() : "",
                sp.getPhanLoai() != null ? sp.getPhanLoai().name() : null,
                giaMin,
                giaBanMin,
                sp.getDiemDanhGiaTb(),
                sp.getSoDanhGia(),
                anh,
                tongTon
        );
    }

    public long demSanPhamDangBan() {
        return sanPhamRepository.countByTrangThai(TrangThaiSanPham.DANG_BAN);
    }
}
