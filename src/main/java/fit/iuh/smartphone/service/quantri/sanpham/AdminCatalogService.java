package fit.iuh.smartphone.service.quantri.sanpham;

import fit.iuh.smartphone.entity.hethong.OutboxEvent;
import fit.iuh.smartphone.entity.sanpham.DanhMuc;
import fit.iuh.smartphone.entity.sanpham.PhanLoaiSanPham;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.sanpham.SanPhamNoiDung;
import fit.iuh.smartphone.entity.sanpham.ThuongHieu;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import fit.iuh.smartphone.event.hethong.OutboxDaGhiEvent;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.repository.hethong.OutboxEventRepository;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import fit.iuh.smartphone.service.chung.LuuTepService;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.chung.ai.NoiDungVectorService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminCatalogService {
    private final DanhMucRepository danhMucRepo;
    private final ThuongHieuRepository thuongHieuRepo;
    private final SanPhamRepository sanPhamRepo;
    private final PhienBanSanPhamRepository phienBanRepo;
    private final SanPhamNoiDungRepository noiDungRepo;
    private final ChiTietDonHangRepository chiTietRepo;
    private final LuuTepService uploadService;
    private final OutboxEventRepository outboxRepo;
    private final ApplicationEventPublisher eventPublisher;

    /** Bao vector store nhung lai san pham (NoiDungVectorService.xuLySuKien) sau khi luu xong. */
    private void ghiOutboxSanPham(Long sanPhamId){
        var suKien=outboxRepo.save(new OutboxEvent("SAN_PHAM",sanPhamId,NoiDungVectorService.SAN_PHAM_THAY_DOI,
            "{\"sanPhamId\":"+sanPhamId+"}",LocalDateTime.now()));
        eventPublisher.publishEvent(new OutboxDaGhiEvent(suKien.getId(),suKien.getEventType()));
    }

    private String required(String s, int max, String field) {
        if (s == null || s.isBlank() || s.strip().length()>max) throw new NghiepVuException(field+" không hợp lệ (tối đa "+max+" ký tự).");
        return s.strip();
    }
    private String optional(String s, int max, String field) {
        if (s!=null && s.length()>max) throw new NghiepVuException(field+" vượt quá "+max+" ký tự.");
        return s==null ? null : s.strip();
    }
    private void amount(BigDecimal n, String field, boolean zero) {
        if(n==null || n.signum()<0 || (!zero && n.signum()==0) || n.scale()>0) throw new NghiepVuException(field+" phải là số tiền nguyên hợp lệ.");
    }
    @Transactional
    public void luuDanhMuc(Integer id, String ten, String moTa, Integer chaId, boolean hienThi) {
        var d=id==null?new DanhMuc():danhMucRepo.findById(id).orElseThrow(()->new NghiepVuException("Không tìm thấy danh mục."));
        d.setTenDanhMuc(required(ten,150,"Tên danh mục")); d.setMoTa(optional(moTa,1000,"Mô tả"));
        if(chaId!=null){
            if(chaId.equals(id)) throw new NghiepVuException("Không thể chọn chính mình làm danh mục cha.");
            var cha=danhMucRepo.findById(chaId).orElseThrow(()->new NghiepVuException("Danh mục cha không tồn tại."));
            for(var x=cha; x!=null; x=x.getDanhMucCha()) if(x.getId().equals(id)) throw new NghiepVuException("Danh mục cha tạo vòng lặp.");
            d.setDanhMucCha(cha);
        } else d.setDanhMucCha(null);
        d.setHienThi(hienThi); danhMucRepo.save(d);
    }
    @Transactional
    public void xoaDanhMuc(Integer id){
        if(sanPhamRepo.existsByDanhMucId(id) || danhMucRepo.existsByDanhMucChaId(id)) throw new NghiepVuException("Danh mục đang được sử dụng. Hãy ẩn thay vì xóa.");
        danhMucRepo.deleteById(id);
    }
    @Transactional
    public void luuThuongHieu(Integer id,String ten,String logo){
        var h=id==null?new ThuongHieu():thuongHieuRepo.findById(id).orElseThrow(()->new NghiepVuException("Không tìm thấy thương hiệu."));
        String value=required(ten,100,"Tên thương hiệu");
        if(thuongHieuRepo.existsByTenThuongHieuIgnoreCaseAndIdNot(value,id==null?-1:id)) throw new NghiepVuException("Thương hiệu đã tồn tại.");
        h.setTenThuongHieu(value);h.setLogoUrl(optional(logo,500,"Logo"));thuongHieuRepo.save(h);
    }
    @Transactional
    public void xoaThuongHieu(Integer id){
        if(sanPhamRepo.existsByThuongHieuId(id)) throw new NghiepVuException("Thương hiệu đã có sản phẩm, không thể xóa.");
        thuongHieuRepo.deleteById(id);
    }
    /**
     * Mã sản phẩm do server cấp, không dùng mã nhập từ trình duyệt.
     * ID tự tăng của MariaDB bảo đảm hai lượt tạo đồng thời nhận hai số khác nhau.
     * Mã tạm UUID chỉ tồn tại trong giao dịch trước khi biết ID của bản ghi.
     */
    @Transactional
    public Long luuSanPham(Long id,String ma,String ten,Integer thuongHieuId,Integer danhMucId,
                           PhanLoaiSanPham loai,TrangThaiSanPham trangThai){
        boolean taoMoi = id == null;
        var sp = taoMoi ? new SanPham() : sanPhamRepo.findById(id)
            .orElseThrow(() -> new NghiepVuException("Sản phẩm không tồn tại."));
        sp.setTenSanPham(required(ten,255,"Tên sản phẩm"));
        sp.setThuongHieu(thuongHieuRepo.findById(thuongHieuId)
            .orElseThrow(() -> new NghiepVuException("Chọn thương hiệu hợp lệ.")));
        var dm = danhMucRepo.findById(danhMucId)
            .orElseThrow(() -> new NghiepVuException("Chọn danh mục hợp lệ."));
        sp.setDanhMuc(dm);
        sp.setPhanLoai(loai);
        if (trangThai == TrangThaiSanPham.DANG_BAN) {
            if (taoMoi || phienBanRepo.countBySanPhamIdAndDangBanTrue(id) == 0)
                throw new NghiepVuException("Cần thêm ít nhất một phiên bản đang bán trước khi mở bán sản phẩm.");
            var visited = new HashSet<Integer>();
            for (var d = dm; d != null; d = d.getDanhMucCha()) {
                if (!visited.add(d.getId()) || !d.isHienThi())
                    throw new NghiepVuException("Danh mục đang bị ẩn. Hãy bật Hiển thị danh mục (bao gồm danh mục cha) trước khi mở bán.");
            }
        }
        sp.setTrangThai(trangThai == null ? TrangThaiSanPham.NHAP : trangThai);
        if (taoMoi) {
            // Cột ma_san_pham trong schema là NOT NULL UNIQUE, vì vậy cần mã tạm trước khi INSERT.
            sp.setMaSanPham("TMP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24));
            sp = sanPhamRepo.saveAndFlush(sp);
            String maMoi = String.format(Locale.ROOT, "SP-%04d", sp.getId());
            // Xử lý dữ liệu cũ đã từng có admin tự nhập mã tương tự ID của bản ghi mới.
            if (sanPhamRepo.existsByMaSanPhamAndIdNot(maMoi, sp.getId())) {
                do {
                    maMoi = "SP-" + sp.getId() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
                } while (sanPhamRepo.existsByMaSanPhamAndIdNot(maMoi, sp.getId()));
            }
            sp.setMaSanPham(maMoi);
        }
        // Sửa sản phẩm: giữ nguyên mã đã được cấp, không nhận mã từ form để tránh trùng.
        var savedId = sanPhamRepo.saveAndFlush(sp).getId();
        ghiOutboxSanPham(savedId);
        return savedId;
    }
    @Transactional
    public void anSanPham(Long id){
        var sp=sanPhamRepo.findById(id).orElseThrow(()->new NghiepVuException("Không tìm thấy sản phẩm."));
        sp.setTrangThai(TrangThaiSanPham.DA_AN);
        ghiOutboxSanPham(id);
    }
    @Transactional
    public void luuPhienBan(Long id,Long sanPhamId,String sku,String mau,String ram,String dungLuong,BigDecimal gia,BigDecimal giaGiam,Integer ton,boolean dangBan){
        var pb=id==null?new PhienBanSanPham():phienBanRepo.findById(id).orElseThrow(()->new NghiepVuException("Không tìm thấy phiên bản."));
        var sanPham=sanPhamRepo.findById(sanPhamId).orElseThrow(()->new NghiepVuException("Không tìm thấy sản phẩm."));
        if(id!=null && !pb.getSanPham().getId().equals(sanPhamId)) throw new NghiepVuException("Không được chuyển phiên bản sang sản phẩm khác.");
        sku=required(sku,50,"SKU").toUpperCase(Locale.ROOT);
        if(phienBanRepo.existsBySkuAndIdNot(sku,id==null?-1L:id))throw new NghiepVuException("SKU đã tồn tại.");
        amount(gia,"Giá",false);
        // 0 nghia la khong co khuyen mai; giaGiam la GIA BAN SAU GIAM (khong phai so tien giam).
        if(giaGiam!=null && giaGiam.signum()==0) giaGiam=null;
        if(giaGiam!=null){amount(giaGiam,"Giá giảm",false);if(giaGiam.compareTo(gia)>=0)throw new NghiepVuException("Giá giảm phải nhỏ hơn giá gốc.");}
        if(ton==null||ton<0)throw new NghiepVuException("Tồn kho không thể âm.");
        pb.setSanPham(sanPham);pb.setSku(sku);pb.setMauSac(required(mau,50,"Màu sắc"));pb.setRam(optional(ram,20,"RAM"));pb.setDungLuong(optional(dungLuong,20,"Dung lượng"));
        pb.setGia(gia);pb.setGiaGiam(giaGiam);pb.setSoLuongTon(ton);pb.setDangBan(dangBan);phienBanRepo.save(pb);
    }
    @Transactional
    public void xoaPhienBan(Long id){
        if(chiTietRepo.existsByPhienBanId(id)) throw new NghiepVuException("Phiên bản đã có giao dịch. Hãy tắt 'Đang bán'.");
        phienBanRepo.deleteById(id);
    }
    /** Mongo noi dung duoc luu rieng; tranh vo tinh ghi de tai lieu giua hai CSDL. */
    public void luuNoiDung(Long sanPhamId,String moTa,String dsAnh){
        var sp=sanPhamRepo.findById(sanPhamId).orElseThrow(()->new NghiepVuException("Sản phẩm không tồn tại."));
        if(moTa!=null&&moTa.length()>20000)throw new NghiepVuException("Mô tả quá dài.");
        List<String> urls=dsAnh==null?List.of():Arrays.stream(dsAnh.split("[\\r\\n]+"))
            .map(String::trim).filter(s->!s.isBlank()).distinct().toList();
        if(urls.size()>12||urls.stream().anyMatch(s->s.length()>1000||!(s.startsWith("https://")||s.startsWith("/uploads/")))) throw new NghiepVuException("Tối đa 12 ảnh, URL HTTPS hoặc /uploads/.");
        var nd=noiDungRepo.findBySanPhamId(sanPhamId).orElseGet(SanPhamNoiDung::new);
        nd.setSanPhamId(sanPhamId);nd.setMaSanPham(sp.getMaSanPham());nd.setMoTa(moTa);nd.setHinhAnh(urls);
        var saved=noiDungRepo.save(nd);
        sp.setNoiDungId(saved.getId());sanPhamRepo.save(sp);
        ghiOutboxSanPham(sanPhamId);
    }
    /** Tải nhiều ảnh trong một lần: kiểm tra tất cả trước, dọn tệp mới nếu lưu gặp lỗi. */
    public void taiNhieuAnh(Long sanPhamId, org.springframework.web.multipart.MultipartFile[] files){
        if(files==null || files.length==0) throw new NghiepVuException("Vui lòng chọn ảnh để tải lên.");
        var sp=sanPhamRepo.findById(sanPhamId).orElseThrow(()->new NghiepVuException("Không tìm thấy sản phẩm."));
        var nd=noiDungRepo.findBySanPhamId(sanPhamId).orElseGet(SanPhamNoiDung::new);
        var urls=new ArrayList<>(nd.getHinhAnh()==null?List.<String>of():nd.getHinhAnh());
        if(urls.size()+files.length>12) throw new NghiepVuException("Một sản phẩm tối đa 12 ảnh; hiện có "+urls.size()+" ảnh.");
        for(var file:files){
            if(file==null || file.isEmpty()) throw new NghiepVuException("Có ảnh trống trong danh sách chọn.");
            var type=uploadService.nhanDien(file);
            if(type!=LuuTepService.LoaiTep.ANH_JPG && type!=LuuTepService.LoaiTep.ANH_PNG)
                throw new NghiepVuException("Chỉ hỗ trợ JPG/PNG.");
            var err=uploadService.kiemTra(file,org.springframework.util.unit.DataSize.ofMegabytes(10),org.springframework.util.unit.DataSize.ofMegabytes(1));
            if(err!=null) throw new NghiepVuException(err);
        }
        var uploaded=new ArrayList<String>();
        try {
            for(var file:files){
                var saved=uploadService.luu(file,java.nio.file.Path.of("san-pham",sanPhamId.toString()));
                uploaded.add(saved.getUrl());
            }
            urls.addAll(uploaded);
            nd.setSanPhamId(sanPhamId);nd.setMaSanPham(sp.getMaSanPham());nd.setHinhAnh(urls);
            var saved=noiDungRepo.save(nd);sp.setNoiDungId(saved.getId());sanPhamRepo.save(sp);
        }catch(RuntimeException ex){
            for(String url:uploaded) try{uploadService.xoa(url);}catch(RuntimeException ignored){}
            throw ex;
        }
    }
    public void taiAnh(Long sanPhamId, org.springframework.web.multipart.MultipartFile file){
        if(file==null||file.isEmpty())throw new NghiepVuException("Vui lòng chọn ảnh để tải lên.");
        var loai=uploadService.nhanDien(file);
        if(loai!=LuuTepService.LoaiTep.ANH_JPG && loai!=LuuTepService.LoaiTep.ANH_PNG)
            throw new NghiepVuException("Chỉ hỗ trợ ảnh JPG hoặc PNG.");
        var error=uploadService.kiemTra(file,org.springframework.util.unit.DataSize.ofMegabytes(10),org.springframework.util.unit.DataSize.ofMegabytes(1));
        if(error!=null)throw new NghiepVuException(error);
        var sp=sanPhamRepo.findById(sanPhamId).orElseThrow(()->new NghiepVuException("Không tìm thấy sản phẩm."));
        var nd=noiDungRepo.findBySanPhamId(sanPhamId).orElseGet(SanPhamNoiDung::new);
        var urls=new ArrayList<>(nd.getHinhAnh()==null?List.<String>of():nd.getHinhAnh());
        if(urls.size()>=12)throw new NghiepVuException("Một sản phẩm tối đa 12 ảnh.");
        var result=uploadService.luu(file,java.nio.file.Path.of("san-pham",sanPhamId.toString()));
        try{
            urls.add(result.getUrl());nd.setSanPhamId(sanPhamId);nd.setMaSanPham(sp.getMaSanPham());nd.setHinhAnh(urls);
            var saved=noiDungRepo.save(nd);sp.setNoiDungId(saved.getId());sanPhamRepo.save(sp);
        }catch(RuntimeException e){uploadService.xoa(result.getUrl());throw e;}
    }
}
