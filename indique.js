(()=>{
const el=id=>document.getElementById(id),money=n=>Number(n).toLocaleString('pt-BR',{style:'currency',currency:'BRL'}),date=s=>new Date(s).toLocaleDateString('pt-BR',{timeZone:'America/Sao_Paulo'})
const safe=s=>String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;')
let seq=0
window.menuxIndique=async()=>{
 const box=el('indique'),token=++seq
 if(!restaurant?.id)return
 const {id,name,slug}=restaurant
 box.innerHTML='<div class="card">Consultando indicações…</div>'
 try{
 const {data:d,error}=await sb.rpc('menux_economia',{p_loja:id})
 if(token!==seq||restaurant?.id!==id)return
 if(error)throw error
 if(!d.dono){box.innerHTML='<div class="card">Apenas o titular da loja pode consultar as indicações.</div>';return}
 const url='https://menuxdelivery.com.br/?indica='+encodeURIComponent(slug)
 const invite='Aqui na '+name+' usamos a MENUX para organizar o cardápio e os pedidos. Quer experimentar na sua loja? Você tem 15 dias grátis. '+url
 const n=d.lojas.filter(x=>x.pagante).length
 const enabled=d.ativa&&!!slug
 box.innerHTML=`<div class="ixGrid"><div><div class="ixHero">
 <div class="ixTag">MENUX &nbsp; / &nbsp; INDICAÇÕES</div>
 <h2>Indique e economize</h2>
 <p>Cada loja que você indicar diretamente vale <b>5% de desconto</b> enquanto ela estiver ativa e pagante. Com 20, sua mensalidade pode chegar a zero.</p>
 <div class="ixScore"><strong>${d.pct}%</strong><div>de desconto<br><small>${n} de 20 lojas pagantes para zerar a mensalidade</small></div></div>
 <div class="ixMeter" aria-hidden="true">${Array.from({length:20},(_,i)=>'<i class="'+(i<d.pct/5?'on':'')+'"></i>').join('')}</div>
 <div class="ixStats"><div>Valor do plano<b>${money(d.base)}</b></div><div>Economia<b>${money(Math.round(d.base*100)/100-d.total)}</b></div><div>Próxima mensalidade<b>${money(d.total)}</b></div></div>
 <small>${d.pendente!=null?'Pix em análise de '+money(d.pendente)+'. O desconto vale para a próxima cobrança.':d.pct===100?'Renovação automática sem Pix se o desconto continuar em 100% no vencimento.':'Estimativa de hoje. O valor acompanha as indicações pagantes na renovação.'}</small>
 ${d.livre?'<p>Ciclo gratuito até '+safe(d.livre.split('-').reverse().join('/'))+'.</p>':''}</div>
 <div class="card ixList"><div class="ixLine"><h3>Suas indicações (${d.lojas.length})</h3><button class="btn" id="ixRefresh">Atualizar</button></div>
 ${d.lojas.map(t=>'<div class="ixLine"><div>'+safe(t.nome)+'<br><small>Cadastro em '+date(t.desde)+'</small></div><strong class="'+(t.pagante?'ixPaid':'')+'">'+(t.pagante?'Pagante':'Sem desconto')+'</strong></div>').join('')||'<p>Os cadastros pelo seu link aparecerão aqui.</p>'}
 <small>Testes e períodos sem pagamento não contam. O desconto volta quando a indicada regulariza a assinatura. Indicações de outras lojas não geram benefícios para você. O limite é 100%, sem saldo em dinheiro.</small></div></div>
 <div class="card ixShare">${enabled?`<h3>Seu link de indicação</h3><div class="ixUrl">${safe(url)}</div>
 <button class="btn primary" id="ixCopy">Copiar meu link</button>
 <a class="btn" id="ixWa" target="_blank" rel="noopener noreferrer" href="https://wa.me/?text=${encodeURIComponent(invite)}">Compartilhar no WhatsApp ↗</a>
 <h3>Story para o Instagram</h3><canvas id="ixArt" width="1080" height="1920" aria-label="Prévia do Story da sua loja"></canvas>
 <button class="btn primary" id="ixSave" disabled>Baixar Story</button><button class="btn" id="ixSend" hidden>Compartilhar imagem</button>
 <small>Publique a imagem nos Stories. Para receber cliques, adicione a figurinha Link e cole seu link de indicação.</small><p role="status" id="ixMsg"></p>`:'<h3>Link de indicação</h3><p>Disponível para lojas com assinatura ativa e em dia.</p>'}</div></div>`
 el('ixRefresh').onclick=window.menuxIndique
 if(!enabled)return
 el('ixCopy').onclick=async e=>{try{await navigator.clipboard.writeText(url);e.target.textContent='Link copiado ✓'}catch{prompt('Copie seu link de indicação',url)}}
 const canvas=el('ixArt')
 await story(canvas,name,url)
 if(token!==seq||restaurant.id!==id)return
 canvas.toBlob(blob=>{
 if(!blob||token!==seq||restaurant.id!==id)return
 const save=el('ixSave'),send=el('ixSend')
 save.disabled=false
 save.onclick=()=>{const a=document.createElement('a');a.href=URL.createObjectURL(blob);a.download='MENUX-Story.png';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),30000)}
 if(typeof File==='function'&&navigator.canShare){const files=[new File([blob],'MENUX-Story.png',{type:'image/png'})];if(navigator.canShare({files})){send.hidden=false;send.style.display='block';send.onclick=async()=>{try{await navigator.share({files})}catch(e){if(e.name!=='AbortError')el('ixMsg').textContent='Baixe a imagem e publique pelo Instagram.'}}}}
 },'image/png')
 }catch(e){if(token!==seq)return;if(el('ixMsg'))el('ixMsg').textContent='Não foi possível gerar o Story. Atualize e tente novamente.';else box.innerHTML='<div class="card">Não foi possível consultar suas indicações. <button class="btn" id="ixRetry">Tentar novamente</button></div>';if(el('ixRetry'))el('ixRetry').onclick=window.menuxIndique}
}
async function story(canvas,name,url){
 const c=canvas.getContext('2d'),gold='#f5cd7b',ink='#131313',white='#fffaf0'
 const bg=c.createRadialGradient(920,400,15,700,470,1230);bg.addColorStop(0,'#59401c');bg.addColorStop(.55,'#211c15');bg.addColorStop(1,'#101010');c.fillStyle=bg;c.fillRect(0,0,1080,1920)
 function rect(x,y,w,h,r,color){c.fillStyle=color;c.beginPath();c.roundRect(x,y,w,h,r);c.fill()}
 function label(s,y,size,color,bold=700,x=540,w=910){c.fillStyle=color;c.font=bold+' '+size+'px Arial,sans-serif';c.textAlign='center';c.fillText(s,x,y,w)}
 c.lineWidth=2;c.strokeStyle='#fbd99124';for(let i=0;i<9;i++){c.beginPath();c.arc(1090,70,220+i*43,0,7);c.stroke()}
 label('M E N U X',238,50,gold,800)
 label('Aqui na',372,43,white,400)
 label(name,465,78,white)
 label('usamos a MENUX',562,84,gold,800)
 label('para organizar o cardápio e os pedidos.',635,43,white,400)
 rect(108,724,864,344,44,'#fff8e9')
 label('CARDÁPIO DIGITAL',799,32,'#755420',800)
 label('15 dias grátis',924,105,ink,800)
 label('Experimente na sua loja',1003,46,'#51442c',400)
 rect(330,1132,420,420,32,'#fff')
 if(typeof QRCode==='undefined')throw Error('QR')
 const host=document.createElement('div')
 new QRCode(host,{text:url,width:350,height:350,colorDark:'#101010',colorLight:'#ffffff',correctLevel:QRCode.CorrectLevel.M})
 const qr=host.querySelector('canvas');if(!qr)throw Error('QR')
 c.drawImage(qr,365,1167,350,350)
 label('Leia o QR Code ou use o link',1633,42,gold)
 label(url.replace('https://',''),1698,35,white,400)
}
})();