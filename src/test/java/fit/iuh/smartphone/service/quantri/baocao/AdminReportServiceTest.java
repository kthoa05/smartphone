package fit.iuh.smartphone.service.quantri.baocao;

import fit.iuh.smartphone.entity.doitra.LoaiYeuCau;
import fit.iuh.smartphone.entity.doitra.TrangThaiYeuCau;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.repository.doitra.YeuCauDoiTraRepository;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminReportServiceTest {
    @Mock DonHangRepository donHangRepo;
    @Mock ChiTietDonHangRepository chiTietRepo;
    @Mock SanPhamRepository sanPhamRepo;
    @Mock SanPhamNoiDungRepository noiDungRepo;
    @Mock KhachHangRepository khachHangRepo;
    @Mock TaiKhoanRepository taiKhoanRepo;
    @Mock YeuCauDoiTraRepository yeuCauRepo;
    @InjectMocks AdminReportService service;

    @Test
    void doanhThuTruTienHoanVaCoNgayKhongCoDon(){
        var from=LocalDate.of(2026,10,1);
        var p=service.period(from,from.plusDays(1),"NGAY");
        var d=new DonHang();
        d.setNgayGiao(LocalDateTime.of(2026,10,1,12,0));
        d.setTrangThai(TrangThaiDonHang.DA_GIAO);
        d.setTrangThaiThanhToan(TrangThaiThanhToan.DA_THANH_TOAN);
        d.setTongThanhToan(new BigDecimal("10000000"));
        d.setTongTienHoan(new BigDecimal("1500000"));
        when(donHangRepo.findByNgayGiaoGreaterThanEqualAndNgayGiaoLessThanAndTrangThaiAndTrangThaiThanhToanNot(
                p.begin(),p.endExclusive(),TrangThaiDonHang.DA_GIAO,TrangThaiThanhToan.CHUA_THANH_TOAN))
                .thenReturn(List.of(d));
        var r=service.revenue(p);
        assertEquals(new BigDecimal("8500000"),r.total());
        assertEquals(1,r.count());
        assertEquals(List.of(new BigDecimal("8500000"),BigDecimal.ZERO),r.series().values());
        assertEquals(List.of(1L,0L),r.orderCounts());
    }

    @Test
    void thongKeDonGomDuTrangThai(){
        var day=LocalDate.of(2026,10,31);
        var p=service.period(day,day,"NGAY");
        var d1=new DonHang();d1.setNgayLap(day.atStartOfDay());d1.setTrangThai(TrangThaiDonHang.CHO_XAC_NHAN);
        var d2=new DonHang();d2.setNgayLap(day.atTime(10,0));d2.setTrangThai(TrangThaiDonHang.DA_HUY);
        when(donHangRepo.findByNgayLapGreaterThanEqualAndNgayLapLessThan(p.begin(),p.endExclusive())).thenReturn(List.of(d1,d2));
        var r=service.orders(p);
        assertEquals(2,r.total());assertEquals(1,r.pending());assertEquals(1,r.cancelled());
        assertEquals(0,r.delivered());assertEquals(List.of(2L),r.series().values());
    }

    @Test
    void khachMoiTheoNgayVaKhachTheoHangGomHangChuaCoKhach(){
        var day=LocalDate.of(2026,11,1);
        var p=service.period(day,day.plusDays(1),"NGAY");
        when(taiKhoanRepo.ngayTaoTrongKhoang(VaiTro.CUSTOMER,p.begin(),p.endExclusive()))
                .thenReturn(List.of(day.atTime(9,0),day.atTime(15,0)));
        when(taiKhoanRepo.countByVaiTro(VaiTro.CUSTOMER)).thenReturn(50L);
        when(khachHangRepo.demTheoHang()).thenReturn(List.of(
                new Object[]{"Đồng",40L},new Object[]{"Bạc",10L},new Object[]{"Kim cương",0L}));
        var r=service.customers(p);
        assertEquals(2,r.newCustomers());
        assertEquals(50,r.totalCustomers());
        assertEquals(List.of(2L,0L),r.newSeries().values());
        assertEquals(List.of("Đồng","Bạc","Kim cương"),r.tierLabels());
        assertEquals(List.of(40L,10L,0L),r.tierValues());
    }

    @Test
    void doiTraDemTheoLoaiTrangThaiVaCongTienHoan(){
        var day=LocalDate.of(2026,11,1);
        var p=service.period(day,day,"NGAY");
        when(yeuCauRepo.thongKeTrongKhoang(p.begin(),p.endExclusive())).thenReturn(List.of(
                new Object[]{LoaiYeuCau.TRA,TrangThaiYeuCau.HOAN_TAT,day.atTime(8,0),new BigDecimal("2000000")},
                new Object[]{LoaiYeuCau.DOI,TrangThaiYeuCau.CHO_DUYET,day.atTime(9,0),null},
                new Object[]{LoaiYeuCau.TRA,TrangThaiYeuCau.TU_CHOI,day.atTime(10,0),null}));
        var r=service.returns(p);
        assertEquals(3,r.total());
        assertEquals(1,r.exchanges());
        assertEquals(2,r.refunds());
        assertEquals(new BigDecimal("2000000"),r.refundedAmount());
        assertEquals(1,r.count(TrangThaiYeuCau.CHO_DUYET.getNhan()));
        assertEquals(0,r.count(TrangThaiYeuCau.DA_DUYET.getNhan()));
        assertEquals(List.of(3L),r.series().values());
    }
}
