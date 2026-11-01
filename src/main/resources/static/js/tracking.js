// User tracking: gom su kien roi gui bang sendBeacon de khong lam cham trang. Tat theo doi thi khong gui gi.
(function () {
    var goc = document.getElementById('tracking');
    var thongBao = document.getElementById('tracking-thong-bao');
    var COOKIE = 'at_tracking';
    var MOT_NAM = 31536000;
    var GUI_MOI_MS = 15000;
    var hangDoi = [];

    var docCaiDat = function () {
        var m = document.cookie.match(new RegExp('(?:^|; )' + COOKIE + '=([^;]*)'));
        return m ? m[1] : '';
    };
    var luuCaiDat = function (v) {
        document.cookie = COOKIE + '=' + v + '; path=/; max-age=' + MOT_NAM + '; SameSite=Lax';
    };
    var dangTat = function () { return docCaiDat() === 'tat'; };

    var gui = function () {
        if (!hangDoi.length || dangTat()) {
            hangDoi = [];
            return;
        }
        var duLieu = new URLSearchParams();
        duLieu.set(goc.dataset.thamSo, goc.dataset.csrf);
        duLieu.set('duLieu', JSON.stringify(hangDoi));
        navigator.sendBeacon(goc.dataset.url, duLieu);
        hangDoi = [];
    };
    var them = function (suKien) {
        if (!dangTat()) { hangDoi.push(suKien); }
    };

    // Thong bao lan dau; nut Quyen rieng tu o footer mo lai de doi lua chon
    var hienThongBao = function (hien) { thongBao.classList.toggle('hidden', !hien); };
    if (!docCaiDat()) { hienThongBao(true); }
    document.getElementById('tracking-dong-y').addEventListener('click', function () { luuCaiDat('bat'); hienThongBao(false); });
    document.getElementById('tracking-tat').addEventListener('click', function () { luuCaiDat('tat'); hangDoi = []; hienThongBao(false); });
    var nutCaiDat = document.getElementById('tracking-cai-dat');
    if (nutCaiDat) { nutCaiDat.addEventListener('click', function () { hienThongBao(true); }); }

    // Su kien theo trang
    var duongDan = location.pathname;
    var thamSo = new URLSearchParams(location.search);
    var mSanPham = duongDan.match(/\/products\/(\d+)$/);
    var sanPhamId = mSanPham ? Number(mSanPham[1]) : null;
    if (sanPhamId) { them({loai: 'VIEW_PRODUCT', sanPhamId: sanPhamId}); }
    var tuKhoa = (thamSo.get('keyword') || '').trim();
    if (tuKhoa) { them({loai: 'SEARCH', tuKhoa: tuKhoa}); }
    if (/\/products\/compare$/.test(duongDan)) {
        (thamSo.get('ids') || '').split(',').map(Number).filter(Boolean).forEach(function (id) {
            them({loai: 'COMPARE', sanPhamId: id});
        });
    }

    // Them gio / Mua ngay: nghe chung o document, khong gan cho tung nut
    document.addEventListener('submit', function (e) {
        var hanhDong = (e.target.getAttribute('action') || '');
        var m = hanhDong.match(/\/cart\/(?:them-nhanh|mua-ngay)\/(\d+)/);
        if (m) {
            them({loai: 'ADD_CART', sanPhamId: Number(m[1])});
        } else if (/\/cart\/them$/.test(hanhDong) && sanPhamId) {
            them({loai: 'ADD_CART', sanPhamId: sanPhamId});
        } else {
            return;
        }
        gui();
    }, true);

    // Thoi gian xem that: chi tinh luc tab dang hien
    var batDau = Date.now(), daXem = 0;
    document.addEventListener('visibilitychange', function () {
        if (document.visibilityState === 'visible') {
            batDau = Date.now();
            return;
        }
        daXem += Date.now() - batDau;
        if (sanPhamId && daXem >= 1000) {
            them({loai: 'DWELL', sanPhamId: sanPhamId, giay: Math.round(daXem / 1000)});
            daXem = 0;
        }
        gui();
    });
    window.addEventListener('pagehide', gui);
    setInterval(gui, GUI_MOI_MS);
    gui();
})();
