(()=>{
const el=id=>document.getElementById(id),money=n=>Number(n).toLocaleString('pt-BR',{style:'currency',currency:'BRL'}),date=s=>new Date(s).toLocaleDateString('pt-BR',{timeZone:'America/Sao_Paulo'})
const safe=s=>String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;')
function simulate(d){
 const bar=el('ixSim'),segments=Array.from(bar.children),base=Math.round(Number(d.base)*100)
 const ids=['ixPct','ixCount','ixSaving','ixPrice','ixLabel','ixHint','ixNote']
 const original=ids.map(id=>el(id).textContent)
 let value=null,timer
 function paint(k){
  segments.forEach((s,i)=>{s.classList.toggle('on',i<k);s.classList.toggle('ixPoint',value!==null&&i===k-1)})
  bar.setAttribute('aria-valuenow',String(k))
 }
 function reset(){
  clearTimeout(timer);value=null
  ids.forEach((id,i)=>el(id).textContent=original[i])
  bar.removeAttribute('data-preview');bar.removeAttribute('aria-valuetext')
  paint(d.pct/5)
 }
 function preview(k){
  k=Math.max(0,Math.min(20,k))
  if(value===k)return
  value=k
  const pct=k*5,price=Math.round(base*(100-pct)/100)
  const shops=k+(k===1?' loja pagante':' lojas pagantes')
  bar.setAttribute('data-preview','')
  paint(k)
  el('ixPct').textContent=pct+'%'
  el('ixCount').textContent='Simulação · '+shops
  el('ixSaving').textContent=money((base-price)/100)
  el('ixPrice').textContent=money(price/100)
  el('ixLabel').textContent='Mensalidade simulada'
  el('ixHint').textContent=k===20?'20 indicações pagantes · Mensalidade grátis!':shops+' · '+pct+'% de desconto'
  el('ixNote').textContent='Simulação. Seu desconto atual é de '+d.pct+'%.'
  bar.setAttribute('aria-valuetext',shops+', '+pct+'% de desconto, mensalidade de '+money(price/100))
 }
 function point(e){
  const r=bar.getBoundingClientRect()
  if(!r.width)return
  clearTimeout(timer)
  preview(1+Math.floor(20*(e.clientX-r.left)/r.width))
 }
 bar.onpointerenter=e=>{if(e.pointerType==='mouse')point(e)}
 bar.onpointermove=point
 bar.onpointerdown=e=>{point(e);if(e.pointerType!=='mouse')bar.setPointerCapture?.(e.pointerId)}
 bar.onpointerleave=e=>{if(e.pointerType==='mouse')reset()}
 bar.onpointerup=e=>{if(e.pointerType!=='mouse')timer=setTimeout(()=>{if(bar.isConnected)reset()},6000)}
 bar.onpointercancel=bar.onblur=reset
 bar.onkeydown=e=>{
  if(e.key==='Escape'){reset();return}
  const k=value??d.pct/5
  const next={ArrowRight:k+1,ArrowUp:k+1,ArrowLeft:k-1,ArrowDown:k-1,Home:0,End:20}[e.key]
  if(typeof next==='number'){e.preventDefault();clearTimeout(timer);preview(next)}
 }
}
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
 <div class="ixScore" style="flex-wrap:nowrap"><strong id="ixPct">${d.pct}%</strong><div>de desconto<br><small id="ixCount">${n} de 20 lojas pagantes para zerar a mensalidade</small></div></div>
 <style>
#indique #ixSim{cursor:pointer;align-items:center;height:42px;margin:0 -2px;touch-action:pan-y;user-select:none;gap:4px;border-radius:6px}
#indique #ixSim:focus-visible{outline:2px solid #efc370;outline-offset:2px}
#indique #ixSim i{pointer-events:none;transition:background .1s,transform .12s}
#indique #ixSim i.ixPoint{background:#ffe5a9;box-shadow:0 0 10px #efc37080;transform:scaleY(1.5)}
#indique #ixHint{font-size:12px;margin:0 0 18px;line-height:1.4}
#indique #ixSim[data-preview]+#ixHint{color:#ffda8b}
#indique .ixStats b,#indique #ixPct{font-variant-numeric:tabular-nums}
#indique #ixPct{font-size:clamp(36px,6vw,56px)}
#indique .ixScore>div{min-width:0}
#indique .ixScore small{min-height:3.1em}
@media(max-width:540px){#indique #ixSim{gap:2px}#indique .ixScore{gap:10px}#indique #ixHint{min-height:2.8em}}
</style>
<div class="ixMeter" id="ixSim" role="slider" tabindex="0" aria-label="Simular desconto por número de lojas pagantes" aria-valuemin="0" aria-valuemax="20" aria-valuenow="${d.pct/5}">${Array.from({length:20},(_,i)=>'<i class="'+(i<d.pct/5?'on':'')+'"></i>').join('')}</div>
 <small id="ixHint">Passe o mouse ou toque na barra para simular.</small><div class="ixStats"><div>Valor do plano<b>${money(d.base)}</b></div><div>Economia<b id="ixSaving">${money(Math.round(d.base*100)/100-d.total)}</b></div><div><span id="ixLabel">Próxima mensalidade</span><b id="ixPrice">${money(d.total)}</b></div></div>
 <small id="ixNote">${d.pendente!=null?'Pix em análise de '+money(d.pendente)+'. O desconto vale para a próxima cobrança.':d.pct===100?'Renovação automática sem Pix se o desconto continuar em 100% no vencimento.':'Estimativa de hoje. O valor acompanha as indicações pagantes na renovação.'}</small>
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
 simulate(d)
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