package fit.iuh.smartphone.service.quantri.baocao;

import fit.iuh.smartphone.service.chung.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Xuất báo cáo thống kê ra file CSV (đặc tả 2.4.7 "Xuất báo cáo thống kê").
 * CSV UTF-8 có BOM để Excel mở đúng tiếng Việt. Dùng chung số liệu với trang thống kê (AdminReportService).
 */
@Service
@RequiredArgsConstructor
public class XuatBaoCaoService {

    /** Các loại báo cáo xuất được: khớp với tab trên trang thống kê + 1 file tổng hợp. */
    public static final List<String> LOAI = List.of("don-hang", "doanh-thu", "ban-chay", "khach-hang", "tong-hop");
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final byte[] BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private final AdminReportService reports;

    /** Nội dung file + tên file gợi ý. */
    public record FileBaoCao(String tenFile, byte[] noiDung) {
    }

    @Transactional(readOnly = true)
    public FileBaoCao xuat(String loai, AdminReportService.Period p, Integer danhMucId, Integer thuongHieuId, int top) {
        if (!LOAI.contains(loai)) {
            throw new NghiepVuException("Loại báo cáo không hợp lệ: " + loai);
        }
        var csv = new Csv();
        csv.dong("Báo cáo thống kê AT Mobile", tieuDe(loai));
        csv.dong("Khoảng thời gian", p.from().format(NGAY) + " - " + p.to().format(NGAY));
        csv.dong("Nhóm theo", switch (p.group()) {
            case "NAM" -> "Năm";
            case "THANG" -> "Tháng";
            default -> "Ngày";
        });
        csv.dong("Xuất lúc", LocalDateTime.now().format(GIO));
        switch (loai) {
            case "don-hang" -> donHang(csv, p);
            case "doanh-thu" -> doanhThu(csv, p);
            case "ban-chay" -> banChay(csv, p, danhMucId, thuongHieuId, top);
            case "khach-hang" -> khachHangVaDoiTra(csv, p);
            default -> {
                donHang(csv, p);
                doanhThu(csv, p);
                banChay(csv, p, null, null, 10);
                khachHangVaDoiTra(csv, p);
            }
        }
        var ten = "thong-ke-" + loai + "_" + p.from() + "_" + p.to() + ".csv";
        var body = csv.toString().getBytes(StandardCharsets.UTF_8);
        var out = new byte[BOM.length + body.length];
        System.arraycopy(BOM, 0, out, 0, BOM.length);
        System.arraycopy(body, 0, out, BOM.length, body.length);
        return new FileBaoCao(ten, out);
    }

    private void donHang(Csv csv, AdminReportService.Period p) {
        var r = reports.orders(p);
        csv.phan("ĐƠN HÀNG");
        csv.dong("Tổng đơn", r.total());
        csv.dong("Tỷ lệ giao thành công (%)", tyLe(r.delivered(), r.total()));
        csv.dong("Tỷ lệ hủy (%)", tyLe(r.cancelled(), r.total()));
        csv.trong();
        csv.dong("Trạng thái", "Số đơn");
        for (int i = 0; i < r.statusLabels().size(); i++) {
            csv.dong(r.statusLabels().get(i), r.statusValues().get(i));
        }
        csv.trong();
        csv.dong("Kỳ", "Số đơn");
        for (int i = 0; i < r.series().labels().size(); i++) {
            csv.dong(r.series().labels().get(i), r.series().values().get(i));
        }
    }

    private void doanhThu(Csv csv, AdminReportService.Period p) {
        var r = reports.revenue(p);
        csv.phan("DOANH THU (đơn đã giao, đã trừ tiền hoàn)");
        csv.dong("Tổng doanh thu (VND)", r.total());
        csv.dong("Số đơn đã giao", r.count());
        csv.trong();
        csv.dong("Kỳ", "Doanh thu (VND)", "Số đơn");
        for (int i = 0; i < r.series().labels().size(); i++) {
            csv.dong(r.series().labels().get(i), r.series().values().get(i), r.orderCounts().get(i));
        }
    }

    private void banChay(Csv csv, AdminReportService.Period p, Integer danhMucId, Integer thuongHieuId, int top) {
        var rows = reports.top(p, danhMucId, thuongHieuId, top == 10 ? 10 : 5);
        csv.phan("SẢN PHẨM BÁN CHẠY (Top " + (top == 10 ? 10 : 5) + ")");
        csv.dong("Hạng", "Mã sản phẩm", "Tên sản phẩm", "Danh mục", "Thương hiệu", "Số lượng bán", "Doanh thu (VND)");
        var hang = 1;
        for (var row : rows) {
            csv.dong(hang++, row.ma(), row.ten(), row.danhMuc(), row.thuongHieu(), row.quantity(), row.revenue());
        }
        if (rows.isEmpty()) {
            csv.dong("Không có sản phẩm bán ra trong khoảng này");
        }
    }

    private void khachHangVaDoiTra(Csv csv, AdminReportService.Period p) {
        var kh = reports.customers(p);
        csv.phan("KHÁCH HÀNG");
        csv.dong("Khách hàng mới trong kỳ", kh.newCustomers());
        csv.dong("Tổng khách hàng hiện tại", kh.totalCustomers());
        csv.trong();
        csv.dong("Hạng thành viên", "Số khách");
        for (int i = 0; i < kh.tierLabels().size(); i++) {
            csv.dong(kh.tierLabels().get(i), kh.tierValues().get(i));
        }
        csv.trong();
        csv.dong("Kỳ", "Khách mới");
        for (int i = 0; i < kh.newSeries().labels().size(); i++) {
            csv.dong(kh.newSeries().labels().get(i), kh.newSeries().values().get(i));
        }

        var dt = reports.returns(p);
        csv.phan("YÊU CẦU ĐỔI / TRẢ");
        csv.dong("Tổng yêu cầu", dt.total());
        csv.dong("Đổi hàng", dt.exchanges());
        csv.dong("Trả hàng & hoàn tiền", dt.refunds());
        csv.dong("Tiền đã hoàn (VND)", dt.refundedAmount());
        csv.trong();
        csv.dong("Trạng thái", "Số yêu cầu");
        for (int i = 0; i < dt.statusLabels().size(); i++) {
            csv.dong(dt.statusLabels().get(i), dt.statusValues().get(i));
        }
        csv.trong();
        csv.dong("Kỳ", "Số yêu cầu");
        for (int i = 0; i < dt.series().labels().size(); i++) {
            csv.dong(dt.series().labels().get(i), dt.series().values().get(i));
        }
    }

    private static String tieuDe(String loai) {
        return switch (loai) {
            case "don-hang" -> "Đơn hàng";
            case "doanh-thu" -> "Doanh thu";
            case "ban-chay" -> "Sản phẩm bán chạy";
            case "khach-hang" -> "Khách hàng & đổi/trả";
            default -> "Tổng hợp";
        };
    }

    private static BigDecimal tyLe(long phan, long tong) {
        return tong == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(phan * 100).divide(BigDecimal.valueOf(tong), 1, RoundingMode.HALF_UP);
    }

    /** Ghi CSV: dấu phẩy phân cách, bao giá trị có ký tự đặc biệt trong ngoặc kép, chống CSV injection. */
    static final class Csv {
        private final StringBuilder sb = new StringBuilder();

        void phan(String ten) {
            trong();
            dong("[" + ten + "]");
        }

        void trong() {
            sb.append("\r\n");
        }

        void dong(Object... cot) {
            var o = new ArrayList<String>();
            for (var c : cot) {
                o.add(o(c));
            }
            sb.append(String.join(",", o)).append("\r\n");
        }

        /** Giá trị bắt đầu bằng = + - @ (vd tên sản phẩm do admin nhập) sẽ bị Excel hiểu là công thức -> thêm dấu '. */
        static String o(Object v) {
            if (v == null) {
                return "";
            }
            var s = v instanceof BigDecimal b ? b.toPlainString() : v.toString();
            if (!(v instanceof Number) && !s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) {
                s = "'" + s;
            }
            if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
                s = "\"" + s.replace("\"", "\"\"") + "\"";
            }
            return s;
        }

        @Override
        public String toString() {
            return sb.toString();
        }
    }
}
