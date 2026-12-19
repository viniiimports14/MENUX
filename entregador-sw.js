self.addEventListener('install',e=>e.waitUntil(self.skipWaiting()));
self.addEventListener('activate',e=>e.waitUntil(self.clients.claim()));
self.addEventListener('push',event=>{
 event.waitUntil(self.registration.showNotification('MENUX Entregador',{body:'Nova entrega vinculada a você.',icon:'./menux-icon-180.png',tag:'menux-entrega'}));
});
self.addEventListener('notificationclick',event=>{
 event.notification.close();
 event.waitUntil((async()=>{
 const url=new URL('./entregador.html',self.location.href).href;
 const list=await self.clients.matchAll({type:'window',includeUncontrolled:true});
 const view=list.find(c=>c.url===url);
 if(view){view.postMessage('refresh');return view.focus()}
 return self.clients.openWindow(url);
 })());
});