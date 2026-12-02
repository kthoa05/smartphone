/* Chọn sản phẩm để so sánh trên trang danh sách (tối đa 3). Lưu localStorage, hiện thanh nổi phía dưới. */
(function () {
    var KEY = 'at_compare_ids';
    var MAX = 3;
    var script = document.currentScript;
    var url = (script && script.getAttribute('data-compare-url')) || '/products/compare';

    function load() {
        try {
            var a = JSON.parse(localStorage.getItem(KEY) || '[]');
            return Array.isArray(a) ? a.map(String).slice(0, MAX) : [];
        } catch (e) { return []; }
    }
    function save(a) { try { localStorage.setItem(KEY, JSON.stringify(a)); } catch (e) { /* bỏ qua */ } }

    var ids = load();
    var bar = document.createElement('div');
    bar.className = 'fixed bottom-4 left-1/2 -translate-x-1/2 z-50 bg-white shadow-xl rounded-full px-5 py-2 flex items-center gap-3 border border-gray-200';
    bar.style.display = 'none';
    var txt = document.createElement('span');
    txt.className = 'text-[13px] font-semibold';
    var go = document.createElement('a');
    go.className = 'px-4 py-2 rounded-full bg-primary text-on-primary text-[13px] font-semibold';
    go.textContent = 'So sánh ngay';
    var clear = document.createElement('button');
    clear.type = 'button';
    clear.className = 'text-[12px] text-gray-500 hover:text-red-600';
    clear.textContent = 'Xóa';
    bar.appendChild(txt); bar.appendChild(go); bar.appendChild(clear);
    document.body.appendChild(bar);

    var boxes = document.querySelectorAll('.cmp-check');

    function refresh() {
        boxes.forEach(function (b) {
            b.checked = ids.indexOf(b.getAttribute('data-id')) >= 0;
            var label = b.parentNode.querySelector('.cmp-label');
            if (label) { label.textContent = 'So sánh (' + ids.length + '/' + MAX + ')'; }
        });
        bar.style.display = ids.length ? 'flex' : 'none';
        txt.textContent = 'Đã chọn ' + ids.length + '/' + MAX + ' sản phẩm';
        go.href = url + '?ids=' + encodeURIComponent(ids.join(','));
    }

    boxes.forEach(function (b) {
        b.addEventListener('change', function () {
            var id = b.getAttribute('data-id');
            var i = ids.indexOf(id);
            if (b.checked && i < 0) {
                if (ids.length >= MAX) {
                    b.checked = false;
                    alert('Chỉ so sánh tối đa ' + MAX + ' sản phẩm cùng lúc.');
                    return;
                }
                ids.push(id);
            } else if (!b.checked && i >= 0) {
                ids.splice(i, 1);
            }
            save(ids);
            refresh();
        });
    });
    clear.addEventListener('click', function () { ids = []; save(ids); refresh(); });
    refresh();
})();