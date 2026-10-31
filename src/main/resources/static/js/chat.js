// Khung chat tro ly AI: gui tin bang fetch, trang khong tai lai. Noi dung luon gan bang textContent de chong XSS.
(function () {
    var nut = document.getElementById('chat-mo');
    var khung = document.getElementById('chat-khung');
    var tin = document.getElementById('chat-tin');
    var form = document.getElementById('chat-form');
    var nhap = document.getElementById('chat-nhap');
    var gui = document.getElementById('chat-gui');
    var DA_MO = 'at_chat_mo';
    var daNap = false;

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

    var napLichSu = function () {
        if (daNap) { return; }
        daNap = true;
        fetch(form.dataset.lichSu)
            .then(function (r) { return r.ok ? r.json() : []; })
            .then(function (ds) { ds.forEach(function (m) { themTin(m.vaiTro, m.noiDung); }); })
            .catch(function () { daNap = false; });
    };

    var moKhung = function (mo) {
        khung.classList.toggle('hidden', !mo);
        khung.classList.toggle('flex', mo);
        nut.classList.toggle('hidden', mo);
        nut.setAttribute('aria-expanded', String(mo));
        try { sessionStorage.setItem(DA_MO, mo ? '1' : ''); } catch (e) { /* trinh duyet chan storage */ }
        if (mo) { napLichSu(); nhap.focus(); }
    };

    nut.addEventListener('click', function () { moKhung(true); });
    document.getElementById('chat-dong').addEventListener('click', function () { moKhung(false); });

    form.addEventListener('submit', function (e) {
        e.preventDefault();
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

    // Enter de gui, Shift+Enter xuong dong
    nhap.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            form.requestSubmit();
        }
    });

    try {
        if (sessionStorage.getItem(DA_MO)) { moKhung(true); }
    } catch (e) { /* trinh duyet chan storage */ }
})();
