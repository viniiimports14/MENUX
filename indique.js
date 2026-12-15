(()=>{
const el=id=>document.getElementById(id),money=n=>Number(n).toLocaleString('pt-BR',{style:'currency',currency:'BRL'}),date=s=>new Date(s).toLocaleDateString('pt-BR',{timeZone:'America/Sao_Paulo'})
const safe=s=>String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;')
function simulate(d){
 const slider=el('ixRange'),base=Math.round(Number(d.base)*100)
 function update(){
  const shops=Number(slider.value),pct=Math.min(100,shops*5+(d.parcela?5:0))
  const price=Math.round(base*(100-pct)/100)
  const label=shops+(shops===1?' loja pagante':' lojas pagantes')
  slider.style.setProperty('--ix-fill',shops*5+'%')
  el('ixTarget').textContent=label
  el('ixSimPct').textContent=pct+'%'
  el('ixSimSaving').textContent=money((base-price)/100)
  el('ixSimPrice').textContent=money(price/100)
  el('ixSimMessage').textContent=shops===20?'Mensalidade grátis enquanto as 20 lojas estiverem ativas e pagantes.':d.parcela?'Inclui os 5% de boas-vindas da mensalidade '+d.parcela+' de 3. Sua cobrança não muda ao arrastar.':'Simulação com o valor do seu plano. Sua cobrança não muda ao arrastar.'
  slider.setAttribute('aria-valuetext',label+', '+pct+'% de desconto, mensalidade de '+money(price/100))
 }
 slider.addEventListener('input',update)
 slider.addEventListener('change',update)
 update()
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
 const invite='Aqui na '+name+' usamos a MENUX para organizar o cardápio e os pedidos. Quer experimentar na sua loja? Pelo meu link, você ganha 15 dias grátis e 5% de desconto nas 3 primeiras mensalidades. '+url
 const n=d.lojas.filter(x=>x.pagante).length
 const enabled=d.ativa&&!!slug
 box.innerHTML=`<div class="ixGrid"><div><div class="ixHero">
 <div class="ixTag">MENUX &nbsp; / &nbsp; INDICAÇÕES</div>
 <h2>Indique e economize</h2>
 <p>Cada loja que você indicar diretamente vale <b>5% de desconto</b> na sua próxima renovação após o primeiro pagamento confirmado, enquanto ela estiver ativa e pagante. Quem se cadastrar pelo seu link ganha 5% nas três primeiras mensalidades.</p>
 <div class="ixScore" style="flex-wrap:nowrap"><strong id="ixPct">${d.pct}%</strong><div>de desconto<br><small id="ixCount">${n} de 20 lojas pagantes para zerar a mensalidade</small></div></div>
 <small>${d.parcela?'Boas-vindas · '+d.parcela+'/3 · 5% + '+d.recorrente+'% por indicações. Limite total de 100%.':''}</small><div class="ixMeter" aria-hidden="true">${Array.from({length:20},(_,i)=>'<i class="'+(i<(d.recorrente??d.pct)/5?'on':'')+'"></i>').join('')}</div>
 <div class="ixStats"><div>Valor do plano<b>${money(d.base)}</b></div><div>Economia<b id="ixSaving">${money(Math.round(d.base*100)/100-d.total)}</b></div><div><span id="ixLabel">Próxima mensalidade</span><b id="ixPrice">${money(d.total)}</b></div></div>
 <small id="ixNote">${d.pendente!=null?'Pix em análise de '+money(d.pendente)+'. O desconto vale para a próxima cobrança.':d.pct===100?'Renovação automática sem Pix se o desconto continuar em 100% no vencimento.':'Estimativa de hoje. O valor acompanha as indicações pagantes na renovação.'}</small>
 ${d.livre?'<p>Ciclo gratuito até '+safe(d.livre.split('-').reverse().join('/'))+'.</p>':''}</div>
 <style>
#indique .ixCalc{padding:clamp(17px,3vw,28px);margin:18px 0 0;background:linear-gradient(145deg,#242119,#181818 65%);border:1px solid #655232;border-radius:18px;color:#fff9ec;min-width:0}
#indique .ixCalc h3{font-weight:700;font-size:clamp(19px,2vw,24px);line-height:1.25;letter-spacing:-.025em;margin:0 0 18px}
#indique .ixCalc label{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:6px;color:#d4cfc4;font-size:14px;font-weight:400;margin:0}
#indique #ixTarget{font-size:16px;color:#ffda8a;font-weight:700}
#indique #ixRange{display:block;appearance:none;-webkit-appearance:none;box-sizing:border-box;width:100%;height:44px;min-height:44px;background:transparent;box-shadow:none;padding:0;border:0;margin:2px 0 0;cursor:grab;accent-color:#efc370;touch-action:pan-y}
#indique #ixRange:active{cursor:grabbing}
#indique #ixRange:focus-visible{outline:2px solid #efc370;outline-offset:2px}
#indique #ixRange::-webkit-slider-runnable-track{height:9px;border-radius:10px;background:linear-gradient(to right,#edbd62 var(--ix-fill),#504837 var(--ix-fill))}
#indique #ixRange::-moz-range-track{height:9px;border-radius:10px;background:linear-gradient(to right,#edbd62 var(--ix-fill),#504837 var(--ix-fill))}
#indique #ixRange::-webkit-slider-thumb{-webkit-appearance:none;appearance:none;width:25px;height:25px;margin-top:-8px;border-radius:50%;border:3px solid #ffe4a9;background:#dea747;box-shadow:0 2px 9px #0008}
#indique #ixRange::-moz-range-thumb{width:19px;height:19px;border-radius:50%;border:3px solid #ffe4a9;background:#dea747;box-shadow:0 2px 9px #0008}
#indique .ixTicks{display:flex;justify-content:space-between;margin:-3px 7px 19px;font-size:12px;color:#ccc4b4;font-variant-numeric:tabular-nums}
#indique .ixCalc .ixStats{border-top:1px solid #ffffff20;padding-top:18px;margin-bottom:14px;gap:12px;font-variant-numeric:tabular-nums}
#indique .ixCalc .ixStats div:last-child{flex-basis:145px}
#indique #ixSimPrice{color:#fff6df}
#indique .ixCalc small{font-size:12px}
@media(max-width:540px){#indique .ixCalc .ixStats div:last-child{flex-basis:100%}#indique .ixCalc .ixStats div{flex-basis:100px}#indique #ixSimPrice{font-size:26px}}
</style>
<section class="ixCalc" aria-labelledby="ixSimTitle">
<h3 id="ixSimTitle">Simule quanto você terá de desconto</h3>
<label for="ixRange">Arraste para simular <output id="ixTarget" for="ixRange"></output></label>
<input id="ixRange" type="range" min="0" max="20" step="1" value="${Math.min(20,n)}" aria-label="Quantidade de lojas indicadas pagantes">
<div class="ixTicks" aria-hidden="true"><span>0</span><span>5</span><span>10</span><span>15</span><span>20</span></div>
<div class="ixStats"><div>Desconto<b id="ixSimPct"></b></div><div>Economia mensal<b id="ixSimSaving"></b></div><div>Você pagaria por mês<b id="ixSimPrice"></b></div></div>
<small id="ixSimMessage"></small></section><div class="card ixList"><div class="ixLine"><h3>Suas indicações (${d.lojas.length})</h3><button class="btn" id="ixRefresh">Atualizar</button></div>
 ${d.lojas.map(t=>'<div class="ixLine"><div>'+safe(t.nome)+'<br><small>Cadastro em '+date(t.desde)+'</small></div><strong class="'+(t.pagante?'ixPaid':'')+'">'+(t.pagante?'Pagante':'Sem desconto')+'</strong></div>').join('')||'<p>Os cadastros pelo seu link aparecerão aqui.</p>'}
 <small>Testes e períodos sem pagamento não contam. O desconto volta quando a indicada regulariza a assinatura. Indicações de outras lojas não geram benefícios para você. O limite é 100%, sem saldo em dinheiro.</small></div></div>
 <div class="card ixShare">${enabled?`<h3>Seu link de indicação</h3><div class="ixUrl">${safe(url)}</div>
 <button class="btn primary" id="ixCopy">Copiar meu link</button>
 <a class="btn" id="ixWa" target="_blank" rel="noopener noreferrer" href="https://wa.me/?text=${encodeURIComponent(invite)}">Compartilhar no WhatsApp ↗</a>
 <h3>Story para o Instagram</h3><canvas id="ixArt" width="1080" height="1920" aria-label="Prévia do Story da sua loja"></canvas>
 <button class="btn primary" id="ixSave" disabled>Baixar Story</button><button class="btn" id="ixSend" hidden>Compartilhar imagem</button>
 <small>O QR Code já leva ao cadastro com a indicação da sua loja.</small><p role="status" id="ixMsg"></p>`:'<h3>Link de indicação</h3><p>Disponível para lojas com assinatura ativa e em dia.</p>'}</div></div>`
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
 label('BENEFÍCIO POR INDICAÇÃO',787,30,'#755420',800)
 label('15 dias grátis',892,94,ink,800)
 label('+ 5% de desconto',969,55,'#815716',800)
 label('nas 3 primeiras mensalidades',1025,40,ink,400)
 rect(295,1124,490,490,32,'#fff')
 if(typeof QRCode==='undefined')throw Error('QR')
 const host=document.createElement('div')
 new QRCode(host,{text:url,width:390,height:390,colorDark:'#101010',colorLight:'#ffffff',correctLevel:QRCode.CorrectLevel.M})
 const qr=host.querySelector('canvas');if(!qr)throw Error('QR')
 c.drawImage(qr,345,1174,390,390)
 label('Escaneie o QR Code',1678,46,gold,800)
 label('para acessar o site e cadastrar sua loja.',1731,37,white,400)
}
})();