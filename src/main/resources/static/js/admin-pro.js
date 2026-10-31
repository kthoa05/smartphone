document.addEventListener('DOMContentLoaded',()=>{
 const toggle=document.querySelector('.mobile-nav-toggle');const sidebar=document.querySelector('.admin-sidebar');
 if(toggle&&sidebar){toggle.addEventListener('click',()=>sidebar.classList.toggle('open'));}
 document.querySelectorAll('[data-confirm]').forEach(form=>form.addEventListener('submit',e=>{
    if(!confirm(form.dataset.confirm||'Xác nhận thao tác này?'))e.preventDefault();
 }));
});
window.adminLine=(element,labels,values,label='Số lượng',money=false)=>{
 if(typeof Chart==='undefined'||!element)return;
 const color='#087cc7';new Chart(element,{type:'line',data:{labels,datasets:[{label,data:values,borderColor:color,backgroundColor:'rgba(8,124,199,.1)',fill:true,tension:.35,pointRadius:3,pointHoverRadius:5,borderWidth:3}]},options:{responsive:true,maintainAspectRatio:false,plugins:{legend:{display:false},tooltip:{callbacks:{label:x=>money?Number(x.parsed.y).toLocaleString('vi-VN')+' ₫':x.parsed.y.toLocaleString('vi-VN')}}},scales:{y:{beginAtZero:true,grid:{color:'#e9eef5'},ticks:{callback:x=>money?Number(x).toLocaleString('vi-VN'):x}},x:{grid:{display:false},ticks:{maxTicksLimit:12}}}}});
};
window.adminBar=(element,labels,values)=>{
 if(typeof Chart==='undefined'||!element)return;
 new Chart(element,{type:'bar',data:{labels,datasets:[{data:values,backgroundColor:['#087cc7','#26a8b8','#f5b44e','#6e81df','#e67c81'],borderRadius:8,maxBarThickness:45}]},options:{indexAxis:'y',maintainAspectRatio:false,responsive:true,plugins:{legend:{display:false}},scales:{x:{beginAtZero:true,grid:{color:'#e9eef5'}},y:{grid:{display:false}}}}});
};
window.adminDonut=(element,labels,values)=>{
 if(typeof Chart==='undefined'||!element)return;
 new Chart(element,{type:'doughnut',data:{labels,datasets:[{data:values,backgroundColor:['#f5b44e','#087cc7','#6e81df','#26a8b8','#e67c81'],borderWidth:3,borderColor:'#fff'}]},options:{maintainAspectRatio:false,responsive:true,cutout:'66%',plugins:{legend:{position:'bottom',labels:{boxWidth:10,usePointStyle:true,font:{size:11}}}}}});
};
