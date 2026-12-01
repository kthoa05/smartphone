package fit.iuh.smartphone.service.quantri.baocao;

import fit.iuh.smartphone.entity.doitra.LoaiYeuCau;
import fit.iuh.smartphone.entity.doitra.TrangThaiYeuCau;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.repository.doitra.YeuCauDoiTraRepository;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminReportService {
    private final DonHangRepository donRepo;
    private final ChiTietDonHangRepository ctRepo;
    private final SanPhamRepository spRepo;
    private final SanPhamNoiDungRepository ndRepo;
    private final KhachHangRepository khRepo;
    private final TaiKhoanRepository tkRepo;
    private final YeuCauDoiTraRepository yeuCauRepo;

    public record Period(LocalDate from,LocalDate to,String group) {
        public LocalDateTime begin(){return from.atStartOfDay();}
        public LocalDateTime endExclusive(){return to.plusDays(1).atStartOfDay();}
    }
    public record Series(List<String> labels,List<Long> values) {}
    public record MoneySeries(List<String> labels,List<BigDecimal> values) {}
    public record OrderReport(long total,long pending,long processing,long delivered,long cancelled,
                              Series series,List<String> statusLabels,List<Long> statusValues,Map<String,Long> statusTable) {}
    public record RevenueReport(BigDecimal total,long count,MoneySeries series,List<Long> orderCounts) {}
    /** Khach moi trong ky + so khach hien tai theo hang (dac ta 2.4.7). */
    public record CustomerReport(long newCustomers,long totalCustomers,Series newSeries,List<String> tierLabels,List<Long> tierValues) {}
    /** Yeu cau doi/tra gui trong ky: theo trang thai, theo loai, tien da hoan (dac ta 2.4.7). */
    public record ReturnReport(long total,long exchanges,long refunds,BigDecimal refundedAmount,Series series,
                               List<String> statusLabels,List<Long> statusValues) {
        public long count(String label){int i=statusLabels.indexOf(label);return i<0?0:statusValues.get(i);}
    }
    public record TopProduct(Long id,String ma,String ten,String anh,String danhMuc,String thuongHieu,Long quantity,BigDecimal revenue) {}

    public Period period(LocalDate from,LocalDate to,String group){
        if(from==null||to==null) {to=LocalDate.now();from=to.withDayOfMonth(1);}
        if(from.isAfter(to))throw new NghiepVuException("Ngày bắt đầu phải trước ngày kết thúc.");
        if(from.plusYears(10).isBefore(to))throw new NghiepVuException("Khoảng thống kê tối đa 10 năm.");
        if(!List.of("NGAY","THANG","NAM").contains(group))group="NGAY";
        return new Period(from,to,group);
    }
    private String key(LocalDate date, String group){
        return switch(group){case "NAM" -> date.format(DateTimeFormatter.ofPattern("yyyy"));
           case "THANG" -> date.format(DateTimeFormatter.ofPattern("MM/yyyy"));
           default -> date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));};
    }
    /** Sinh day thoi gian ke ca ngay khong co du lieu. */
    private List<String> buckets(Period p){
        var list=new ArrayList<String>();
        LocalDate d=p.from();
        while(!d.isAfter(p.to())){
            list.add(key(d,p.group()));
            d=switch(p.group()){case "NAM" -> d.withDayOfYear(1).plusYears(1);case "THANG" -> d.withDayOfMonth(1).plusMonths(1);default -> d.plusDays(1);};
        }
        return list;
    }
    @Transactional(readOnly=true)
    public OrderReport orders(Period p){
        var rows=donRepo.findByNgayLapGreaterThanEqualAndNgayLapLessThan(p.begin(),p.endExclusive());
        var counts=new LinkedHashMap<String,Long>();
        for(var s:TrangThaiDonHang.values())counts.put(s.getNhan(),0L);
        var seriesMap=new LinkedHashMap<String,Long>();for(var b:buckets(p))seriesMap.put(b,0L);
        for(var d:rows){counts.merge(d.getTrangThai().getNhan(),1L,Long::sum);seriesMap.merge(key(d.getNgayLap().toLocalDate(),p.group()),1L,Long::sum);}
        long waiting=counts.get(TrangThaiDonHang.CHO_XAC_NHAN.getNhan());
        long processing=counts.get(TrangThaiDonHang.DA_XAC_NHAN.getNhan())+counts.get(TrangThaiDonHang.DANG_VAN_CHUYEN.getNhan());
        return new OrderReport(rows.size(),waiting,processing,counts.get(TrangThaiDonHang.DA_GIAO.getNhan()),
           counts.get(TrangThaiDonHang.DA_HUY.getNhan()),new Series(new ArrayList<>(seriesMap.keySet()),new ArrayList<>(seriesMap.values())),
           new ArrayList<>(counts.keySet()),new ArrayList<>(counts.values()),counts);
    }
    @Transactional(readOnly=true)
    public RevenueReport revenue(Period p){
        var rows=donRepo.findByNgayGiaoGreaterThanEqualAndNgayGiaoLessThanAndTrangThaiAndTrangThaiThanhToanNot(
            p.begin(),p.endExclusive(),TrangThaiDonHang.DA_GIAO,TrangThaiThanhToan.CHUA_THANH_TOAN);
        var bucket=new LinkedHashMap<String,BigDecimal>();
        var counts=new LinkedHashMap<String,Long>();
        for(var b:buckets(p)){bucket.put(b,BigDecimal.ZERO);counts.put(b,0L);}
        BigDecimal total=BigDecimal.ZERO;
        for(var d:rows){
            BigDecimal net=d.getTongThanhToan().subtract(d.getTongTienHoan()==null?BigDecimal.ZERO:d.getTongTienHoan()).max(BigDecimal.ZERO);
            total=total.add(net);var k=key(d.getNgayGiao().toLocalDate(),p.group());
            bucket.merge(k,net,BigDecimal::add);counts.merge(k,1L,Long::sum);
        }
        return new RevenueReport(total,rows.size(),new MoneySeries(new ArrayList<>(bucket.keySet()),new ArrayList<>(bucket.values())),new ArrayList<>(counts.values()));
    }
    @Transactional(readOnly=true)
    public CustomerReport customers(Period p){
        var seriesMap=new LinkedHashMap<String,Long>();for(var b:buckets(p))seriesMap.put(b,0L);
        var ngayTao=tkRepo.ngayTaoTrongKhoang(VaiTro.CUSTOMER,p.begin(),p.endExclusive());
        for(var t:ngayTao)seriesMap.merge(key(t.toLocalDate(),p.group()),1L,Long::sum);
        var tierLabels=new ArrayList<String>();var tierValues=new ArrayList<Long>();
        for(var row:khRepo.demTheoHang()){tierLabels.add((String)row[0]);tierValues.add(((Number)row[1]).longValue());}
        return new CustomerReport(ngayTao.size(),tkRepo.countByVaiTro(VaiTro.CUSTOMER),
            new Series(new ArrayList<>(seriesMap.keySet()),new ArrayList<>(seriesMap.values())),tierLabels,tierValues);
    }
    @Transactional(readOnly=true)
    public ReturnReport returns(Period p){
        var seriesMap=new LinkedHashMap<String,Long>();for(var b:buckets(p))seriesMap.put(b,0L);
        var status=new LinkedHashMap<String,Long>();for(var t:TrangThaiYeuCau.values())status.put(t.getNhan(),0L);
        long doi=0,tra=0;BigDecimal hoan=BigDecimal.ZERO;
        var rows=yeuCauRepo.thongKeTrongKhoang(p.begin(),p.endExclusive());
        for(var row:rows){
            var loai=(LoaiYeuCau)row[0];var tt=(TrangThaiYeuCau)row[1];var ngay=(LocalDateTime)row[2];var tien=(BigDecimal)row[3];
            if(loai==LoaiYeuCau.DOI)doi++;else tra++;
            status.merge(tt.getNhan(),1L,Long::sum);
            seriesMap.merge(key(ngay.toLocalDate(),p.group()),1L,Long::sum);
            if(tien!=null)hoan=hoan.add(tien);
        }
        return new ReturnReport(rows.size(),doi,tra,hoan,new Series(new ArrayList<>(seriesMap.keySet()),new ArrayList<>(seriesMap.values())),
            new ArrayList<>(status.keySet()),new ArrayList<>(status.values()));
    }
    @Transactional(readOnly=true)
    public List<TopProduct> top(Period p,Integer category,Integer brand,int limit){
        if(limit!=5&&limit!=10)throw new NghiepVuException("Chỉ hỗ trợ Top 5 hoặc Top 10.");
        var results=ctRepo.topSanPham(p.begin(),p.endExclusive(),TrangThaiDonHang.DA_GIAO,
             TrangThaiThanhToan.CHUA_THANH_TOAN,category,brand);
        var ids=results.stream().limit(limit).map(row->(Long)row[0]).toList();
        if(ids.isEmpty())return List.of();
        var products=new HashMap<Long,SanPham>();spRepo.findAllById(ids).forEach(p0->products.put(p0.getId(),p0));
        var images=new HashMap<Long,String>();ndRepo.findBySanPhamIdIn(ids).forEach(nd->images.put(nd.getSanPhamId(),nd.anhDaiDien()));
        var out=new ArrayList<TopProduct>();
        for(var row:results.stream().limit(limit).toList()){
            Long id=(Long)row[0];var sp=products.get(id);if(sp==null)continue;
            out.add(new TopProduct(id,sp.getMaSanPham(),sp.getTenSanPham(),images.get(id),sp.getDanhMuc().getTenDanhMuc(),
                sp.getThuongHieu().getTenThuongHieu(),((Number)row[1]).longValue(),(BigDecimal)row[2]));
        }
        return out;
    }
}
