package fit.iuh.smartphone.service.quantri.kinhdoanh;

import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import java.util.HashMap;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.TaoTaiKhoanForm;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.TaiKhoanAdminView;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.KhuyenMaiForm;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.HangThanhVienForm;
import fit.iuh.smartphone.dto.quantri.kinhdoanh.DanhGiaAdminView;
import fit.iuh.smartphone.entity.khuyenmai.KhuyenMai;
import fit.iuh.smartphone.entity.khuyenmai.LoaiGiam;
import fit.iuh.smartphone.entity.khuyenmai.TrangThaiKhuyenMai;
import fit.iuh.smartphone.entity.taikhoan.HangThanhVien;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.entity.taikhoan.QuanTriVien;
import fit.iuh.smartphone.entity.taikhoan.TaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.entity.taikhoan.VaiTro;
import fit.iuh.smartphone.repository.danhgia.DanhGiaRepository;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.khuyenmai.KhuyenMaiRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.taikhoan.HangThanhVienRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.repository.taikhoan.QuanTriVienRepository;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AdminBusinessService {
    private final KhuyenMaiRepository kmRepo;
    private final HangThanhVienRepository hangRepo;
    private final TaiKhoanRepository tkRepo;
    private final KhachHangRepository khRepo;
    private final QuanTriVienRepository qtRepo;
    private final DonHangRepository donRepo;
    private final DiaChiGiaoHangRepository diaChiRepo;
    private final DanhGiaRepository dgRepo;
    private final SanPhamRepository spRepo;
    private final PasswordEncoder encoder;

    private String req(String v,int max,String name) {
        if(v==null||v.isBlank()||v.strip().length()>max)throw new NghiepVuException(name+" là bắt buộc (tối đa "+max+" ký tự).");
        return v.strip();
    }
    private String opt(String v,int max,String name){if(v!=null&&v.length()>max)throw new NghiepVuException(name+" quá dài.");return v==null?null:v.strip();}
    private void positive(BigDecimal v, boolean allowZero, String n){if(v==null||v.signum()<0||(!allowZero&&v.signum()==0))throw new NghiepVuException(n+" phải là số dương.");}
    @Transactional
    public void luuKhuyenMai(Long id, String ma,String ten,String moTa,LoaiGiam loai,BigDecimal giaTri,BigDecimal toiDa,
                             BigDecimal donMin,Integer maxLuot,Integer moiKhach,Integer hangId,boolean edu,boolean donDau,
                             TrangThaiKhuyenMai trangThai,LocalDateTime batDau,LocalDateTime ketThuc,List<Long> sanPhamIds){
        var km=id==null?new KhuyenMai():kmRepo.findById(id).orElseThrow(()->new NghiepVuException("Không tìm thấy khuyến mãi."));
        ma=req(ma,50,"Mã khuyến mãi").toUpperCase(Locale.ROOT);
        if(kmRepo.findByMaKhuyenMaiIgnoreCase(ma).filter(k->!Objects.equals(k.getId(),id)).isPresent())throw new NghiepVuException("Mã khuyến mãi đã tồn tại.");
        if(loai==null)throw new NghiepVuException("Vui lòng chọn loại giảm.");
        positive(giaTri,false,"Giá trị giảm");if(loai==LoaiGiam.PHAN_TRAM&&giaTri.compareTo(BigDecimal.valueOf(100))>0)throw new NghiepVuException("Giảm phần trăm tối đa 100%.");
        positive(donMin,true,"Đơn tối thiểu");if(toiDa!=null)positive(toiDa,false,"Giảm tối đa");
        if(maxLuot==null||maxLuot<1||maxLuot<km.getSoLuotDaDung()||moiKhach==null||moiKhach<1||moiKhach>maxLuot) throw new NghiepVuException("Lượt sử dụng không hợp lệ.");
        if(batDau==null||ketThuc==null||!ketThuc.isAfter(batDau))throw new NghiepVuException("Ngày kết thúc phải sau ngày bắt đầu.");
        km.setMaKhuyenMai(ma);km.setTenKhuyenMai(req(ten,200,"Tên chương trình"));km.setMoTa(opt(moTa,1000,"Mô tả"));
        km.setLoaiGiam(loai);km.setGiaTriGiam(giaTri);km.setGiamToiDa(toiDa);km.setDonToiThieu(donMin);km.setSoLuotToiDa(maxLuot);km.setSoLuotMoiKhach(moiKhach);
        km.setHangToiThieu(hangId==null?null:hangRepo.findById(hangId).orElseThrow(()->new NghiepVuException("Hạng không tồn tại.")));
        km.setChiChoSinhVien(edu);km.setChiDonDauTien(donDau);km.setTrangThai(trangThai==null?TrangThaiKhuyenMai.TAM_NGUNG:trangThai);
        km.setNgayBatDau(batDau);km.setNgayKetThuc(ketThuc);
        var ids=new HashSet<>(sanPhamIds==null?List.<Long>of():sanPhamIds);
        if(ids.size()!=spRepo.findAllById(ids).size()) throw new NghiepVuException("Có sản phẩm áp dụng không tồn tại.");
        km.getSanPhamIds().clear();km.getSanPhamIds().addAll(ids);kmRepo.save(km);
    }
    @Transactional
    public void xoaKhuyenMai(Long id){
        var km=kmRepo.findById(id).orElseThrow(()->new NghiepVuException("Không tìm thấy khuyến mãi."));
        if(km.getSoLuotDaDung()>0||donRepo.existsByKhuyenMaiId(id)) {km.setTrangThai(TrangThaiKhuyenMai.TAM_NGUNG);return;}
        kmRepo.delete(km);
    }
    @Transactional
    public void luuHang(Integer id,String ma,String ten,Integer thuTu,BigDecimal nguong,String quyenLoi){
        var h=id==null?new HangThanhVien():hangRepo.findById(id).orElseThrow(()->new NghiepVuException("Hạng không tồn tại."));
        ma=req(ma,20,"Mã hạng").toUpperCase(Locale.ROOT);
        if(hangRepo.findByMaHang(ma).filter(x->!Objects.equals(x.getId(),id)).isPresent()) throw new NghiepVuException("Mã hạng đã tồn tại.");
        if(thuTu==null||thuTu<0||hangRepo.existsByThuTuAndIdNot(thuTu,id==null?-1:id))throw new NghiepVuException("Thứ tự hạng đã tồn tại hoặc không hợp lệ.");
        var otherTiers=hangRepo.findAllByOrderByThuTuAsc();
        if(id==null){
            int next=otherTiers.stream().mapToInt(HangThanhVien::getThuTu).max().orElse(0)+1;
            if(thuTu!=next) throw new NghiepVuException("Hạng mới phải có thứ tự " + next + ".");
            if(!otherTiers.isEmpty()){
                var highest=otherTiers.get(otherTiers.size()-1);
                if(nguong==null || nguong.compareTo(highest.getTongTienToiThieu())<=0)
                    throw new NghiepVuException("Ngưỡng hạng mới phải lớn hơn " + highest.getTongTienToiThieu().toPlainString() + " ₫ (" + highest.getTenHang() + ").");
            }
        }else if(!Objects.equals(thuTu,h.getThuTu())){
            throw new NghiepVuException("Không đổi thứ tự hạng đã tồn tại để tránh ảnh hưởng khách hàng/voucher.");
        }
        positive(nguong,true,"Ngưỡng chi tiêu");
        for(var other:hangRepo.findAll()) {
            if(Objects.equals(id,other.getId()))continue;
            if(other.getThuTu()<thuTu && other.getTongTienToiThieu().compareTo(nguong)>=0)
                throw new NghiepVuException("Ngưỡng chi tiêu phải tăng theo thứ tự hạng.");
            if(other.getThuTu()>thuTu && other.getTongTienToiThieu().compareTo(nguong)<=0)
                throw new NghiepVuException("Ngưỡng chi tiêu phải thấp hơn hạng kế tiếp.");
        }
        h.setMaHang(ma);h.setTenHang(req(ten,50,"Tên hạng"));h.setThuTu(thuTu);h.setTongTienToiThieu(nguong);h.setMoTaQuyenLoi(opt(quyenLoi,1000,"Quyền lợi"));hangRepo.save(h);
    }
    @Transactional
    public void xoaHang(Integer id){
        if(khRepo.existsByHangId(id)||kmRepo.existsByHangToiThieuId(id))throw new NghiepVuException("Hạng đang được sử dụng bởi khách hàng/voucher.");
        hangRepo.deleteById(id);
    }
    @Transactional
    public void taoTaiKhoan(String email,String sdt,String hoTen,String matKhau,VaiTro vaiTro){
        email=req(email,150,"Email").toLowerCase(Locale.ROOT);sdt=req(sdt,20,"Số điện thoại");hoTen=req(hoTen,150,"Họ tên");
        if(!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))throw new NghiepVuException("Email không hợp lệ.");
        if(!sdt.matches("[0-9+]{9,15}"))throw new NghiepVuException("Số điện thoại không hợp lệ.");
        if(tkRepo.existsByEmail(email)||tkRepo.existsBySoDienThoai(sdt))throw new NghiepVuException("Email hoặc số điện thoại đã được sử dụng.");
        if(matKhau==null||matKhau.length()<8||matKhau.length()>72)throw new NghiepVuException("Mật khẩu phải có 8–72 ký tự.");
        if(vaiTro==null)throw new NghiepVuException("Vai trò không hợp lệ.");
        var tk=new TaiKhoan();tk.setEmail(email);tk.setSoDienThoai(sdt);tk.setHoTen(hoTen);tk.setMatKhauHash(encoder.encode(matKhau));
        tk.setVaiTro(vaiTro);tk.setDaKichHoat(true);tk.setTrangThai(TrangThaiTaiKhoan.HOAT_DONG);
        tk=tkRepo.saveAndFlush(tk);
        if(vaiTro==VaiTro.CUSTOMER){
            var h=hangRepo.findFirstByOrderByThuTuAsc().orElseThrow(()->new NghiepVuException("Cần tạo hạng thành viên trước."));
            var k=new KhachHang();k.setTaiKhoan(tk);k.setMaKhachHang("KH"+String.format("%08d",tk.getId()));k.setHang(h);khRepo.save(k);
        } else {var admin=new QuanTriVien();admin.setTaiKhoan(tk);admin.setMaAdmin("AD"+String.format("%08d",tk.getId()));qtRepo.save(admin);}
    }
    @Transactional
    public void suaTaiKhoan(Long id,String hoTen,String sdt){
        var tk=tkRepo.findById(id).orElseThrow(()->new NghiepVuException("Tài khoản không tồn tại."));
        if(tk.getVaiTro()==VaiTro.CUSTOMER)throw new NghiepVuException("Không thể sửa thông tin cá nhân khách hàng hoặc tự gán hạng.");
        sdt=req(sdt,20,"Số điện thoại");if(!sdt.matches("[0-9+]{9,15}")||tkRepo.existsBySoDienThoaiAndIdNot(sdt,id))throw new NghiepVuException("Số điện thoại đã dùng hoặc không hợp lệ.");
        tk.setHoTen(req(hoTen,150,"Họ tên"));tk.setSoDienThoai(sdt);
    }
    @Transactional
    public void khoaTaiKhoan(Long id,Long currentAdmin,boolean khoa,String lyDo){
        var tk=tkRepo.findById(id).orElseThrow(()->new NghiepVuException("Tài khoản không tồn tại."));
        if(tk.getVaiTro()==VaiTro.ADMIN || id.equals(currentAdmin))throw new NghiepVuException("Không khóa tài khoản quản trị qua màn này.");
        tk.setTrangThai(khoa?TrangThaiTaiKhoan.BI_KHOA:TrangThaiTaiKhoan.HOAT_DONG);
        tk.setLyDoKhoa(khoa?req(lyDo,500,"Lý do khóa"):null);tk.setNguoiKhoaId(khoa?currentAdmin:null);tk.setNgayKhoa(khoa?LocalDateTime.now():null);
    }
    @Transactional
    public void datLaiMatKhau(Long id,String matKhau){
        var tk=tkRepo.findById(id).orElseThrow(()->new NghiepVuException("Tài khoản không tồn tại."));
        if(tk.isAdmin())throw new NghiepVuException("Không đặt lại mật khẩu Admin từ màn quản lý khách.");
        if(matKhau==null||matKhau.length()<8||matKhau.length()>72)throw new NghiepVuException("Mật khẩu mới cần 8–72 ký tự.");
        tk.setMatKhauHash(encoder.encode(matKhau));
    }
    @Transactional
    public void duyetDanhGia(Long id, boolean hienThi, String lyDo, Long adminId){
        var dg=dgRepo.findById(id).orElseThrow(()->new NghiepVuException("Không tìm thấy đánh giá."));
        if(!hienThi)dg.setLyDoAn(req(lyDo,500,"Lý do ẩn"));else dg.setLyDoAn(null);
        dg.setHienThi(hienThi);dg.setAdminAnId(hienThi?null:adminId);dg.setNgayAn(hienThi?null:LocalDateTime.now());
        dgRepo.saveAndFlush(dg);spRepo.tinhLaiDiemDanhGia(List.of(dg.getSanPhamId()));
    }

    // ---------- Danh sách cho trang admin: lọc + phân trang trong CSDL, trả DTO (không trả entity) ----------

    public static final int SO_DONG_MOI_TRANG = 20;

    private static PageRequest trang(int trang) {
        return PageRequest.of(Math.max(trang, 0), SO_DONG_MOI_TRANG, Sort.by(Sort.Direction.DESC, "id"));
    }

    private static String chuanHoaTuKhoa(String q) {
        return q == null ? "" : q.strip();
    }

    @Transactional(readOnly = true)
    public Page<KhuyenMai> danhSachKhuyenMai(String q, TrangThaiKhuyenMai trangThai, int trang) {
        return kmRepo.timChoAdmin(chuanHoaTuKhoa(q), trangThai, trang(trang));
    }

    /** Tài khoản + hồ sơ khách (hạng, sinh viên) của đúng trang đang xem: 2 truy vấn, không N+1. */
    @Transactional(readOnly = true)
    public Page<TaiKhoanAdminView> danhSachTaiKhoan(String q, VaiTro vaiTro, TrangThaiTaiKhoan trangThai,
                                                    Integer hangId, int trang) {
        var page = tkRepo.timChoAdmin(chuanHoaTuKhoa(q), vaiTro, trangThai, hangId, trang(trang));
        var ids = page.getContent().stream().map(TaiKhoan::getId).toList();
        var khachTheoId = new HashMap<Long, KhachHang>();
        khRepo.findAllById(ids).forEach(k -> khachTheoId.put(k.getTaiKhoanId(), k));
        return page.map(tk -> TaiKhoanAdminView.tu(tk, khachTheoId.get(tk.getId())));
    }

    @Transactional(readOnly = true)
    public Page<DanhGiaAdminView> danhSachDanhGia(String q, Boolean hienThi, Integer sao, Long sanPhamId, int trang) {
        var page = dgRepo.timChoAdmin(chuanHoaTuKhoa(q), hienThi, sao, sanPhamId, trang(trang));
        var spIds = page.getContent().stream().map(d -> d.getSanPhamId()).distinct().toList();
        var tenTheoId = new HashMap<Long, String>();
        spRepo.findAllById(spIds).forEach(sp -> tenTheoId.put(sp.getId(), sp.getTenSanPham()));
        return page.map(d -> DanhGiaAdminView.tu(d, tenTheoId.get(d.getSanPhamId())));
    }

    // ---------- Nhận form đã @Valid từ controller ----------

    @Transactional
    public void luuKhuyenMai(KhuyenMaiForm f) {
        luuKhuyenMai(f.getId(), f.getMaKhuyenMai(), f.getTenKhuyenMai(), f.getMoTa(), f.getLoaiGiam(), f.getGiaTriGiam(),
                f.getGiamToiDa(), f.getDonToiThieu(), f.getSoLuotToiDa(), f.getSoLuotMoiKhach(), f.getHangToiThieuId(),
                f.isChiChoSinhVien(), f.isChiDonDauTien(), f.getTrangThai(), f.getNgayBatDau(), f.getNgayKetThuc(),
                f.getSanPhamIds());
    }

    @Transactional
    public void luuHang(HangThanhVienForm f) {
        luuHang(f.getId(), f.getMaHang(), f.getTenHang(), f.getThuTu(), f.getTongTienToiThieu(), f.getMoTaQuyenLoi());
    }

    @Transactional
    public void taoTaiKhoan(TaoTaiKhoanForm f) {
        taoTaiKhoan(f.getEmail(), f.getSoDienThoai(), f.getHoTen(), f.getMatKhau(), f.getVaiTro());
    }

    // ---------- Dữ liệu cho ô chọn (dropdown) ----------

    @Transactional(readOnly = true)
    public List<HangThanhVien> dsHang() {
        return hangRepo.findAllByOrderByThuTuAsc();
    }

    @Transactional(readOnly = true)
    public List<SanPham> dsSanPhamTheoTen() {
        return spRepo.findAll(Sort.by("tenSanPham"));
    }

    // ---------- Chi tiết khách hàng cho admin (đặc tả 2.4.2) ----------

    /** Hồ sơ khách + sổ địa chỉ + toàn bộ lịch sử đơn. Không có mật khẩu trong dữ liệu trả về. */
    public record ChiTietKhachHang(KhachHang khach, List<DiaChiGiaoHang> diaChis, List<DonHang> donHangs) {
    }

    @Transactional(readOnly = true)
    public ChiTietKhachHang chiTietKhachHang(Long id) {
        var khach = khRepo.findById(id).orElseThrow(() -> new NghiepVuException("Không tìm thấy khách hàng."));
        khach.getTaiKhoan().getHoTen(); // nạp tài khoản + hạng trước khi đóng transaction
        khach.getHang().getTenHang();
        return new ChiTietKhachHang(khach, diaChiRepo.findByKhachHangIdOrderByLaMacDinhDescIdAsc(id),
                donRepo.findAllByKhachHangTaiKhoanIdOrderByNgayLapDesc(id));
    }
}
