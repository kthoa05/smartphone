package fit.iuh.smartphone.dto.khachhang.taikhoan;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** Du lieu trang Thong ke ca nhan trong khoang [tu, den]. cacThang xep tang dan theo thoi gian. */
public record ThongKeView(
        LocalDate tu,
        LocalDate den,
        int tongDon,          // moi don dat trong khoang, ke ca dang xu ly va da huy
        int soDonThanhCong,   // don da giao, da thanh toan
        int soDonHuy,
        BigDecimal tongChi,   // da tru tien hoan
        List<ThongKeThang> cacThang
) {
    public BigDecimal giaTriTrungBinh() {
        return soDonThanhCong == 0 ? BigDecimal.ZERO
                : tongChi.divide(BigDecimal.valueOf(soDonThanhCong), 0, RoundingMode.HALF_UP);
    }

    public int tyLeHuy() {
        return tongDon == 0 ? 0 : Math.round(soDonHuy * 100f / tongDon);
    }

    /** Thang co nhieu don nhat; null neu chua co don thanh cong. */
    public ThongKeThang thangNhieuDon() {
        return cacThang.stream().filter(t -> t.soDon() > 0)
                .max(Comparator.comparingInt(ThongKeThang::soDon)).orElse(null);
    }

    /** Thang chi nhieu nhat; null neu chua chi tieu. */
    public ThongKeThang thangChiNhieu() {
        return cacThang.stream().filter(t -> t.tien().signum() > 0)
                .max(Comparator.comparing(ThongKeThang::tien)).orElse(null);
    }

    public double donMoiThang() {
        return cacThang.isEmpty() ? 0 : (double) soDonThanhCong / cacThang.size();
    }
}
