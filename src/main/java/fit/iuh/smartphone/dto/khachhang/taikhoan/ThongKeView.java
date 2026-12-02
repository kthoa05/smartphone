package fit.iuh.smartphone.dto.khachhang.taikhoan;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** Dữ liệu trang Thống kê cá nhân trong khoảng [tu, den]. cacThang xếp tăng dần theo thời gian. */
public record ThongKeView(
        LocalDate tu,
        LocalDate den,
        int tongDon,          // mọi đơn đặt trong khoảng, kể cả đang xử lý và đã hủy
        int soDonThanhCong,   // đơn đã giao, đã thanh toán
        int soDonHuy,
        BigDecimal tongChi,   // đã trừ tiền hoàn
        List<ThongKeThang> cacThang
) {
    public BigDecimal giaTriTrungBinh() {
        return soDonThanhCong == 0 ? BigDecimal.ZERO
                : tongChi.divide(BigDecimal.valueOf(soDonThanhCong), 0, RoundingMode.HALF_UP);
    }

    public int tyLeHuy() {
        return tongDon == 0 ? 0 : Math.round(soDonHuy * 100f / tongDon);
    }

    /** Tháng có nhiều đơn nhất; null nếu chưa có đơn thành công. */
    public ThongKeThang thangNhieuDon() {
        return cacThang.stream().filter(t -> t.soDon() > 0)
                .max(Comparator.comparingInt(ThongKeThang::soDon)).orElse(null);
    }

    /** Tháng chi nhiều nhất; null nếu chưa chi tiêu. */
    public ThongKeThang thangChiNhieu() {
        return cacThang.stream().filter(t -> t.tien().signum() > 0)
                .max(Comparator.comparing(ThongKeThang::tien)).orElse(null);
    }

    public double donMoiThang() {
        return cacThang.isEmpty() ? 0 : (double) soDonThanhCong / cacThang.size();
    }
}
