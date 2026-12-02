document.addEventListener('DOMContentLoaded',()=>{
 const toggle=document.querySelector('.mobile-nav-toggle');const sidebar=document.querySelector('.admin-sidebar');
 if(toggle&&sidebar){toggle.addEventListener('click',()=>sidebar.classList.toggle('open'));}
 document.querySelectorAll('[data-confirm]').forEach(form=>form.addEventListener('submit',e=>{
    if(!confirm(form.dataset.confirm||'Xác nhận thao tác này?'))e.preventDefault();
 }));
});
// Chế độ tối: màu chữ / lưới / viền của biểu đồ đọc theo class "dark" trên <html> (xem static/js/theme.js)
const adminToi=()=>document.documentElement.classList.contains('dark');
const adminMauBieuDo=()=>{if(typeof Chart==='undefined')return;Chart.defaults.color=adminToi()?'#9aa4ae':'#666';Chart.defaults.borderColor=adminToi()?'#2c3238':'rgba(0,0,0,0.1)';};
window.adminLine=(element,labels,values,label='Số lượng',money=false)=>{
 if(typeof Chart==='undefined'||!element)return;adminMauBieuDo();
 const color='#087cc7';new Chart(element,{type:'line',data:{labels,datasets:[{label,data:values,borderColor:color,backgroundColor:'rgba(8,124,199,.1)',fill:true,tension:.35,pointRadius:3,pointHoverRadius:5,borderWidth:3}]},options:{responsive:true,maintainAspectRatio:false,plugins:{legend:{display:false},tooltip:{callbacks:{label:x=>money?Number(x.parsed.y).toLocaleString('vi-VN')+' ₫':x.parsed.y.toLocaleString('vi-VN')}}},scales:{y:{beginAtZero:true,grid:{color:adminToi()?'#2c3238':'#e9eef5'},ticks:{callback:x=>money?Number(x).toLocaleString('vi-VN'):x}},x:{grid:{display:false},ticks:{maxTicksLimit:12}}}}});
};
window.adminBar=(element,labels,values)=>{
 if(typeof Chart==='undefined'||!element)return;adminMauBieuDo();
 new Chart(element,{type:'bar',data:{labels,datasets:[{data:values,backgroundColor:['#087cc7','#26a8b8','#f5b44e','#6e81df','#e67c81'],borderRadius:8,maxBarThickness:45}]},options:{indexAxis:'y',maintainAspectRatio:false,responsive:true,plugins:{legend:{display:false}},scales:{x:{beginAtZero:true,grid:{color:'#e9eef5'}},y:{grid:{display:false}}}}});
};
window.adminDonut=(element,labels,values)=>{
 if(typeof Chart==='undefined'||!element)return;adminMauBieuDo();
 new Chart(element,{type:'doughnut',data:{labels,datasets:[{data:values,backgroundColor:['#f5b44e','#087cc7','#6e81df','#26a8b8','#e67c81'],borderWidth:3,borderColor:adminToi()?'#181c20':'#fff'}]},options:{maintainAspectRatio:false,responsive:true,cutout:'66%',plugins:{legend:{position:'bottom',labels:{boxWidth:10,usePointStyle:true,font:{size:11}}}}}});
};


// Toggle chỉ hiển thị mật khẩu trong ô nhập, không đọc/hiển thị mật khẩu hash đã lưu.
document.addEventListener('DOMContentLoaded', () => {
  document.querySelectorAll('[data-password-toggle]').forEach(btn => {
    btn.addEventListener('click', () => {
      const input = document.getElementById(btn.dataset.passwordToggle);
      if (!input) return;
      const show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      const icon = btn.querySelector('.material-symbols-outlined');
      if (icon) icon.textContent = show ? 'visibility_off' : 'visibility';
      btn.setAttribute('aria-pressed', String(show));
      btn.setAttribute('aria-label', show ? 'Ẩn mật khẩu' : 'Hiện mật khẩu');
      btn.setAttribute('title', show ? 'Ẩn mật khẩu' : 'Hiện mật khẩu');
    });
  });
  // Giao diện nhiều lựa chọn: ALL là lựa chọn trực quan, không gửi lên backend (chỉ chấp nhận Long).
  document.querySelectorAll('select[data-all-products]').forEach(select => {
    const allOption = Array.from(select.options).find(o => o.value === 'ALL');
    if (!allOption) return;
    let lastWasAll = allOption.selected;
    select.addEventListener('change', () => {
      const others = Array.from(select.options).filter(o => o !== allOption && o.selected);
      if (allOption.selected && (!lastWasAll || others.length === 0)) {
        Array.from(select.options).forEach(o => { if (o !== allOption) o.selected = false; });
      } else if (others.length > 0) {
        allOption.selected = false;
      } else {
        allOption.selected = true;
      }
      lastWasAll = allOption.selected;
    });
    // Disable ALL khi submit => Spring MVC không phải ép chuỗi 'ALL' sang Long.
    const form = select.closest('form');
    if (form) {
      form.addEventListener('submit', () => { allOption.disabled = true; });
      form.addEventListener('reset', () => {
        Promise.resolve().then(() => { allOption.disabled = false; lastWasAll = allOption.selected; });
      });
    }
  });
});


// Lưu nội dung/URL ảnh không tải lại trang: thành công mới xóa dữ liệu trong giao diện.
document.addEventListener('DOMContentLoaded', () => {
  const form = document.getElementById('content-save-form');
  if (!form || !window.fetch || !window.FormData) return;
  const feedback = document.getElementById('content-save-feedback');
  const button = form.querySelector('button[type="submit"]');
  const showMessage = (message, isError) => {
    feedback.textContent = message;
    feedback.className = 'admin-flash ' + (isError ? 'error' : 'success');
    feedback.setAttribute('role', isError ? 'alert' : 'status');
    feedback.hidden = false;
    // Thông báo đặt đầu mục nội dung thay vì ở cuối sau các ô nhập dài.
    if (feedback.getBoundingClientRect().top < 0) {
      feedback.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  };
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    if (!form.reportValidity()) return;
    const urls = document.getElementById('content-anhUrls');
    // Tránh vô tình xóa danh sách ảnh đã lưu sau khi form được xóa trắng.
    if (form.dataset.hadImages === 'true' && !urls.value.trim() &&
        !window.confirm('Danh sách URL trống sẽ xóa toàn bộ ảnh đã lưu. Bạn có muốn tiếp tục?')) return;

    const savedHasImages = !!urls.value.trim();
    const originalText = button.textContent;
    button.disabled = true;
    button.textContent = 'Đang lưu...';
    feedback.hidden = true;
    try {
      const response = await fetch(form.dataset.ajaxUrl, {
        method: 'POST',
        credentials: 'same-origin',
        headers: { 'Accept': 'application/json' },
        body: new FormData(form) // bao gồm _csrf được Thymeleaf tự chèn
      });
      const isJson = (response.headers.get('content-type') || '').includes('application/json');
      if (!isJson) throw new Error('Không nhận được phản hồi hợp lệ. Hãy kiểm tra phiên đăng nhập và thử lại.');
      const result = await response.json();
      if (!response.ok || result.success !== true) {
        throw new Error(result.message || 'Không thể lưu nội dung sản phẩm.');
      }
      // Chỉ xóa các trường nhập và preview khi server xác nhận đã lưu.
      document.getElementById('content-moTa').value = '';
      urls.value = '';
      const uploadInput = document.getElementById('content-anh');
      if (uploadInput) uploadInput.value = '';
      const preview = document.querySelector('#content .product-preview');
      if (preview) preview.remove();
      // Trên máy chủ các ảnh vẫn còn; F5 sẽ nạp lại danh sách để tiếp tục chỉnh sửa.
      form.dataset.hadImages = String(savedHasImages);
      showMessage(result.message || 'Lưu thành công. Các ô và ảnh xem trước đã được xóa.', false);
    } catch (error) {
      // Giữ nguyên các ô nhập, preview để người quản trị sửa và gửi lại.
      showMessage(error.message || 'Lưu thất bại. Vui lòng kiểm tra và thử lại.', true);
    } finally {
      button.disabled = false;
      button.textContent = originalText;
    }
  });
});


// Flash thông báo theo hành động: tự biến mất sau vài giây, không giữ thông báo cũ.
document.addEventListener('DOMContentLoaded', () => {
  document.querySelectorAll('[data-auto-dismiss]').forEach(node => {
    const ms = Number(node.dataset.autoDismiss) || 6500;
    window.setTimeout(() => { node.hidden = true; }, ms);
  });
  const fileInput = document.getElementById('content-anh');
  const fileList = document.getElementById('upload-file-list');
  if (fileInput && fileList) {
    fileInput.addEventListener('change', () => {
      const files = Array.from(fileInput.files || []);
      fileList.textContent = files.length ? `Đã chọn ${files.length} ảnh: ${files.map(f=>f.name).join(', ')}` : '';
      const tooLarge = files.some(f=>f.size > 10*1024*1024);
      if (files.length>12 || tooLarge) {
        fileList.textContent += ' — Vui lòng chọn tối đa 12 ảnh, mỗi ảnh không quá 10 MB.';
        fileList.style.color='#b02939';
        fileInput.setCustomValidity('Ảnh vượt giới hạn hoặc chọn quá 12 ảnh.');
      } else {
        fileList.style.color='#326689';
        fileInput.setCustomValidity('');
      }
    });
  }
});
