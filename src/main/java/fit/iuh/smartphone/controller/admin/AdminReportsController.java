package fit.iuh.smartphone.controller.admin;

import fit.iuh.smartphone.repository.DanhMucRepository;
import fit.iuh.smartphone.repository.ThuongHieuRepository;
import fit.iuh.smartphone.service.AdminReportService;
import fit.iuh.smartphone.service.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminReportsController {
    private final AdminReportService reports;
    private final DanhMucRepository danhMucRepo;
    private final ThuongHieuRepository thuongHieuRepo;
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
        var p=common(m,tu,den,nhom);m.addAttribute("report",reports.revenue(p));return "admin/report-revenue";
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
        return "admin/report-top";
    }
}
