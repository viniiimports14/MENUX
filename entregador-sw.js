self.addEventListener('notificationclick',event=>{
 event.notification.close();
 event.waitUntil((async()=>{
 const url=new URL('./entregador.html',self.location.href).href;
 const list=await self.clients.matchAll({type:'window',includeUncontrolled:true});
 const view=list.find(c=>c.url===url);
 if(view)return view.focus();
 return self.clients.openWindow(url);
 })());
});