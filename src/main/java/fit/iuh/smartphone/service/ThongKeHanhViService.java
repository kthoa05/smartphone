package fit.iuh.smartphone.service;

import fit.iuh.smartphone.dto.ThongKeHanhViView;
import fit.iuh.smartphone.dto.ThongKeHanhViView.MucXep;
import fit.iuh.smartphone.entity.SanPham;
import fit.iuh.smartphone.entity.SuKienNguoiDung;
import fit.iuh.smartphone.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Thong ke hanh vi cho admin tu user_event: phieu Xem -> Them gio -> Dat hang, san pham xem nhieu, tu khoa. */
@Service
@RequiredArgsConstructor
public class ThongKeHanhViService {

    private static final int SO_NGAY = 30;
    private static final int SO_MUC_XEP = 10;

    private final MongoTemplate mongoTemplate;
    private final SanPhamRepository sanPhamRepository;

    public ThongKeHanhViView thongKe() {
        var tu = Instant.now().minus(Duration.ofDays(SO_NGAY));
        var xep = xepHang(tu, "sanPhamId", TrackingService.LOAI_XEM);
        var ids = xep.stream().map(d -> d.get("_id", Number.class).longValue()).toList();
        var ten = sanPhamRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(SanPham::getId, Function.identity()));
        var xemNhieu = xep.stream()
                .map(d -> {
                    var id = d.get("_id", Number.class).longValue();
                    var sp = ten.get(id);
                    return new MucXep(sp != null ? sp.getTenSanPham() : "Sản phẩm #" + id, soLan(d));
                }).toList();
        var tuKhoa = xepHang(tu, "tuKhoa", "SEARCH").stream()
                .map(d -> new MucXep(d.getString("_id"), soLan(d))).toList();
        return new ThongKeHanhViView(SO_NGAY, demPhien(tu, TrackingService.LOAI_XEM),
                demPhien(tu, TrackingService.LOAI_THEM_GIO), demPhien(tu, TrackingService.LOAI_MUA), xemNhieu, tuKhoa);
    }

    private List<Document> xepHang(Instant tu, String truong, String loai) {
        var gop = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("loai").is(loai).and("ts").gte(tu).and(truong).ne(null)),
                Aggregation.group(truong).count().as("soLan"),
                Aggregation.sort(Sort.Direction.DESC, "soLan"),
                Aggregation.limit(SO_MUC_XEP));
        return mongoTemplate.aggregate(gop, SuKienNguoiDung.class, Document.class).getMappedResults();
    }

    private long demPhien(Instant tu, String loai) {
        var dk = new Query(Criteria.where("loai").is(loai).and("ts").gte(tu));
        return mongoTemplate.findDistinct(dk, "sessionId", SuKienNguoiDung.class, String.class).size();
    }

    private static long soLan(Document d) {
        return d.get("soLan", Number.class).longValue();
    }
}
