package fit.iuh.smartphone.controller.quantri.baocao;

import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.quantri.baocao.AdminReportService;
import fit.iuh.smartphone.service.quantri.baocao.XuatBaoCaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminReportsController {
    public record RevenuePeak(String label,java.math.BigDecimal amount,long orderCount) {}
    private final AdminReportService reports;
    private final DanhMucRepository danhMucRepo;
    private final ThuongHieuRepository thuongHieuRepo;
    private final XuatBaoCaoService xuatBaoCao;
    @GetMapping("/thong-ke")
    public String index(){return "redirect:/admin/thong-ke/don-hang";}
    private AdminReportService.Period common(Model model,LocalDate tu,LocalDate den,String nhom){
        try{
            var p=reports.period(tu,den,nhom);model.addAttribute("tu",p.from());model.addAttribute("den",p.to());model.addAttribute("nhom",p.group());return p;
        }catch(NghiepVuException e){model.addAttribute("error",e.getMessage());var p=reports.period(null,null,"NGAY");
            model.addAttribute("tu",p.from());model.addAttribute("den",p.to());model.addAttribute("nhom",p.group());return p;}
    }
    @GetMapping("/thong-ke/don-hang")
    public String orders(@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate tu,
       @RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate den,
       @RequestParam(defaultValue="NGAY")String nhom,Model m){
        var p=common(m,tu,den,nhom);var r=reports.orders(p);m.addAttribute("report",r);return "admin/report-orders";
    }
    @GetMapping("/thong-ke/doanh-thu")
    public String revenue(@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate tu,
       @RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate den,
       @RequestParam(defaultValue="NGAY")String nhom,Model m){
        var p=common(m,tu,den,nhom);
        var r=reports.revenue(p);
        m.addAttribute("report",r);
        m.addAttribute("singleDay",p.from().equals(p.to()) && "NGAY".equals(p.group()));
        m.addAttribute("averageRevenue",r.count()>0?r.total().divide(java.math.BigDecimal.valueOf(r.count()),0,java.math.RoundingMode.HALF_UP):java.math.BigDecimal.ZERO);
        var active=new java.util.ArrayList<RevenuePeak>();
        for(int i=0;i<r.series().labels().size();i++){
            if(r.series().values().get(i).signum()>0)
                active.add(new RevenuePeak(r.series().labels().get(i),r.series().values().get(i),r.orderCounts().get(i)));
        }
        active.sort(java.util.Comparator.comparing(RevenuePeak::amount).reversed());
        m.addAttribute("revenuePeaks",active.stream().limit(5).toList());
        m.addAttribute("activePeriods",active.size());
        return "admin/report-revenue";
    }
    /** Khach hang moi, khach theo hang, yeu cau doi/tra (dac ta 2.4.7). */
    @GetMapping("/thong-ke/khach-hang")
    public String customers(@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate tu,
       @RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate den,
       @RequestParam(defaultValue="NGAY")String nhom,Model m){
        var p=common(m,tu,den,nhom);
        m.addAttribute("kh",reports.customers(p));
        m.addAttribute("dt",reports.returns(p));
        return "admin/report-customers";
    }

    /** Xuat bao cao CSV (dac ta 2.4.7): loai = don-hang | doanh-thu | ban-chay | khach-hang | tong-hop. */
    @GetMapping("/thong-ke/xuat")
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue="tong-hop")String loai,
       @RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate tu,
       @RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate den,
       @RequestParam(defaultValue="NGAY")String nhom,@RequestParam(required=false)Integer danhMucId,
       @RequestParam(required=false)Integer thuongHieuId,@RequestParam(defaultValue="5")int top){
        AdminReportService.Period p;
        try{
            p=reports.period(tu,den,nhom);
        }catch(NghiepVuException e){
            return ResponseEntity.badRequest().contentType(MediaType.TEXT_PLAIN).body(e.getMessage().getBytes(StandardCharsets.UTF_8));
        }
        if(!XuatBaoCaoService.LOAI.contains(loai)){
            return ResponseEntity.badRequest().contentType(MediaType.TEXT_PLAIN)
                .body(("Loại báo cáo không hợp lệ: "+loai).getBytes(StandardCharsets.UTF_8));
        }
        var file=xuatBaoCao.xuat(loai,p,danhMucId,thuongHieuId,top);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(file.tenFile()).build().toString())
            .contentType(new MediaType("text","csv",StandardCharsets.UTF_8))
            .body(file.noiDung());
    }

    @GetMapping("/thong-ke/ban-chay")
    public String top(@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate tu,
       @RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate den,
       @RequestParam(defaultValue="THANG")String nhom,@RequestParam(required=false)Integer danhMucId,
       @RequestParam(required=false)Integer thuongHieuId,@RequestParam(defaultValue="5")int top,Model m){
        var p=common(m,tu,den,nhom);m.addAttribute("top",top==10?10:5);
        m.addAttribute("danhMucId",danhMucId);m.addAttribute("thuongHieuId",thuongHieuId);
        m.addAttribute("danhMucs",danhMucRepo.findAll());m.addAttribute("thuongHieus",thuongHieuRepo.findAllByOrderByTenThuongHieuAsc());
        var rows=reports.top(p,danhMucId,thuongHieuId,top==10?10:5);
        m.addAttribute("rows",rows);
        m.addAttribute("topNames",rows.stream().map(AdminReportService.TopProduct::ten).toList());
        m.addAttribute("topQuantities",rows.stream().map(AdminReportService.TopProduct::quantity).toList());
        m.addAttribute("topTotalQuantity",rows.stream().mapToLong(AdminReportService.TopProduct::quantity).sum());
        m.addAttribute("topRevenue",rows.stream().map(AdminReportService.TopProduct::revenue).reduce(java.math.BigDecimal.ZERO,java.math.BigDecimal::add));
        m.addAttribute("topAverageQuantity",rows.isEmpty()?0:Math.round(rows.stream().mapToLong(AdminReportService.TopProduct::quantity).sum()*1.0/rows.size()));
        return "admin/report-top";
    }
}
