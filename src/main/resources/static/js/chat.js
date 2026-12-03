// Khung chat trợ lý AI: gửi tin bằng fetch, trang không tải lại. Nội dung luôn gán bằng textContent để chống XSS.
(function () {
    var nut = document.getElementById('chat-mo');
    var khung = document.getElementById('chat-khung');
    var tin = document.getElementById('chat-tin');
    var form = document.getElementById('chat-form');
    var nhap = document.getElementById('chat-nhap');
    var gui = document.getElementById('chat-gui');
    var DA_MO = 'at_chat_mo'; // sessionStorage: khung đang mở thì sang trang khác vẫn mở
    var daNap = false;         // đã tải lịch sử chưa (chỉ tải 1 lần)

    // Thêm 1 bong bóng chat. vaiTro: khach (phải, xanh) | troLy (trái) | loi (đỏ)
    var themTin = function (vaiTro, noiDung) {
        var o = document.createElement('div');
        o.className = 'max-w-[85%] rounded-2xl px-3.5 py-2.5 whitespace-pre-wrap break-words ' + (vaiTro === 'khach'
            ? 'self-end rounded-br-md bg-primary text-on-primary'
            : (vaiTro === 'loi'
                ? 'self-start rounded-bl-md bg-error-container text-on-error-container'
                : 'self-start rounded-bl-md bg-surface-container-lowest border border-outline-variant/40'));
        o.textContent = noiDung;
        tin.appendChild(o);
        tin.scrollTop = tin.scrollHeight;
        return o;
    };

    var tien = function (v) { return Number(v).toLocaleString('vi-VN') + 'đ'; };
    // POST tới /chat/{duongDan} kèm CSRF token lấy từ input ẩn trong form (Spring Security bắt buộc)
    var goiApi = function (duongDan) {
        var thamSo = new URLSearchParams();
        var csrf = form.querySelector('input[type="hidden"]');
        thamSo.set(csrf.name, csrf.value);
        return fetch(form.action.replace('/tin-nhan', duongDan), {method: 'POST', body: thamSo});
    };
    // 1 dòng "nhãn ..... giá trị" trong thẻ đơn nháp
    var dongThe = function (nhan, giaTri) {
        var d = document.createElement('div');
        d.className = 'flex justify-between gap-3';
        var a = document.createElement('span'), b = document.createElement('span');
        a.textContent = nhan;
        b.textContent = giaTri;
        b.className = 'font-semibold tabular-nums text-right';
        d.append(a, b);
        return d;
    };
    // Tạo nút; chinh = true là nút chính (nền xanh)
    var taoNut = function (chu, chinh, xuLy) {
        var b = document.createElement('button');
        b.type = 'button';
        b.textContent = chu;
        b.className = 'flex-1 px-3 py-2 rounded-lg text-[13px] font-semibold ' + (chinh ? 'bg-primary text-on-primary' : 'bg-surface-container-high');
        b.addEventListener('click', xuLy);
        return b;
    };
    // Thẻ xác nhận đơn nháp. Đơn thật chỉ tạo khi khách bấm nút này.
    var hienThe = function (n) {
        var the = document.createElement('div');
        the.className = 'don-nhap self-stretch rounded-2xl border-2 border-primary bg-surface-container-lowest p-3.5 text-[13px] flex flex-col gap-1.5';
        var tieuDe = document.createElement('div');
        tieuDe.className = 'font-bold text-[14px]';
        tieuDe.textContent = 'Xác nhận đơn hàng';
        var sp = document.createElement('div');
        sp.textContent = n.soLuong + ' x ' + n.tenSanPham + ' (' + n.phienBan + ')';
        var diaChi = document.createElement('div');
        diaChi.className = 'text-on-surface-variant';
        diaChi.textContent = 'Giao đến: ' + n.nguoiNhan + ', ' + n.diaChi;
        var hang = document.createElement('div');
        hang.className = 'flex gap-2 mt-2';
        the.append(tieuDe, sp, dongThe('Tạm tính', tien(n.tamTinh)), dongThe('Phí vận chuyển', tien(n.phiVanChuyen)),
            dongThe('Tổng thanh toán', tien(n.tongThanhToan)), dongThe('Thanh toán', 'Khi nhận hàng (COD)'), diaChi, hang);
        hang.append(taoNut('Hủy', false, function () {
            goiApi('/don-nhap/huy').finally(function () { the.remove(); });
        }), taoNut('Xác nhận đặt hàng', true, function () {
            hang.querySelectorAll('button').forEach(function (b) { b.disabled = true; });
            goiApi('/don-nhap/xac-nhan')
                .then(function (r) { return r.json(); })
                .then(function (d) {
                    the.remove();
                    if (d.loi) { themTin('loi', d.loi); return; }
                    themTin('troLy', 'Đã đặt đơn #' + d.maDon + '. Bạn theo dõi trong Lịch sử đơn hàng nhé.');
                })
                .catch(function () { themTin('loi', 'Chưa đặt được đơn, bạn kiểm tra Lịch sử đơn hàng trước khi thử lại nhé'); });
        }));
        tin.querySelectorAll('.don-nhap').forEach(function (cu) { cu.remove(); }); // chỉ hiện 1 thẻ mới nhất
        tin.appendChild(the);
        requestAnimationFrame(function () { tin.scrollTop = tin.scrollHeight; });
    };

    // Lần đầu mở khung: GET /chat/lich-su vẽ lại tin cũ, rồi GET /chat/don-nhap (200 thì hiện lại thẻ)
    var napLichSu = function () {
        if (daNap) { return; }
        daNap = true;
        fetch(form.dataset.lichSu)
            .then(function (r) { return r.ok ? r.json() : []; })
            .then(function (ds) {
                ds.forEach(function (m) { themTin(m.vaiTro, m.noiDung); });
                return fetch(form.action.replace('/tin-nhan', '/don-nhap'));
            })
            .then(function (r) { return r.status === 200 ? r.json() : null; })
            .then(function (n) { if (n) { hienThe(n); } })
            .catch(function () { daNap = false; });
    };

    // Mở / đóng khung chat
    var moKhung = function (mo) {
        khung.classList.toggle('hidden', !mo);
        khung.classList.toggle('flex', mo);
        nut.classList.toggle('hidden', mo);
        nut.setAttribute('aria-expanded', String(mo));
        try { sessionStorage.setItem(DA_MO, mo ? '1' : ''); } catch (e) { /* trình duyệt chặn storage */ }
        if (mo) { napLichSu(); nhap.focus(); }
    };

    nut.addEventListener('click', function () { moKhung(true); });
    document.getElementById('chat-dong').addEventListener('click', function () { moKhung(false); });

    // Gửi câu hỏi: POST /chat/tin-nhan (noiDung + _csrf), chờ tối đa 90 giây
    form.addEventListener('submit', function (e) {
        e.preventDefault(); // không submit form kiểu thường (không tải lại trang)
        var noiDung = nhap.value.trim();
        if (!noiDung || gui.disabled) { return; }
        var duLieu = new URLSearchParams(new FormData(form));
        themTin('khach', noiDung);
        nhap.value = '';
        gui.disabled = true;
        var dangGo = themTin('troLy', 'Đang trả lời...');
        var huy = new AbortController();
        var hen = setTimeout(function () { huy.abort(); }, 90000);
        fetch(form.action, {method: 'POST', body: duLieu, signal: huy.signal})
            .then(function (r) { return r.json(); })
            .then(function (d) {
                dangGo.remove();
                themTin(d.loi ? 'loi' : 'troLy', d.loi || d.traLoi);
                if (d.donNhap) { hienThe(d.donNhap); } // AI vừa tạo đơn nháp -> hiện thẻ xác nhận
            })
            .catch(function () {
                dangGo.remove();
                themTin('loi', 'Không kết nối được trợ lý, bạn thử lại sau nhé');
            })
            .finally(function () {
                clearTimeout(hen);
                gui.disabled = false;
                nhap.focus();
            });
    });

    // Enter để gửi, Shift+Enter xuống dòng
    nhap.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            form.requestSubmit();
        }
    });

    try {
        if (sessionStorage.getItem(DA_MO)) { moKhung(true); }
    } catch (e) { /* trình duyệt chặn storage */ }
})();
