(async()=>{
const el=id=>document.getElementById(id), root=el('parcerias'),form=el('adesao'),master=!form, cfg=window.MENUX_CONFIG,db=master?sb:window.supabase.createClient(cfg.supabaseUrl,cfg.supabaseAnonKey)
const escape=v=>String(v??'').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;')
const money=n=>Number(n).toLocaleString('pt-BR',{style:'currency',currency:'BRL'}),date=v=>new Date(v).toLocaleDateString('pt-BR',{timeZone:'America/Sao_Paulo'})
const state={pending:'Em análise',active:'Ativo',suspended:'Suspenso',demo:'Demonstração',trial:'Teste',paused:'Pausada',expired:'Vencida',cancelled:'Cancelada',blocked:'Bloqueada',past_due:'Em atraso',canceled:'Cancelada'}
async function read(req){const {data,error}=await req;if(error)throw error;return data}
function warn(e){if(e.code==='23505')e=Error('Este Instagram ou cadastro já está vinculado a outro parceiro. Confira os dados antes de ativar.');if(master)alert(e.message);else el('aviso').textContent=e.message}
root.insertAdjacentHTML('beforebegin','<style>#parcerias{overflow-wrap:anywhere}#parcerias article{padding:20px;border:1px solid #554733;border-radius:18px;margin:16px 0;background:#191919;color:#f7f4eb}#parcerias .prrow{display:flex;align-items:center;flex-wrap:wrap;gap:12px;padding:12px 0;border-bottom:1px solid #ffffff17}#parcerias .prrow>span{flex:1 1 145px}#parcerias b{color:#efca80;font-size:1.18em}#parcerias input,#parcerias select{width:auto;max-width:100%;padding:10px}#parcerias button{width:auto;padding:10px 14px;cursor:pointer}#parcerias h2{margin:6px 0}#parcerias small{color:#c4beb2}</style>')
let uid
async function render(){
const people=await read(db.from('menux_partners').select('*').order('created_at',{ascending:false}))
if(!master&&!people.length){form.hidden=false;return}
const [refs,credits]=await Promise.all([read(db.rpc('menux_indicacoes')),read(db.from('menux_partner_commissions').select('*').order('created_at',{ascending:false}))])
const sum=arr=>money(arr.reduce((s,x)=>s+Number(x.commission_amount),0))
const open=credits.filter(c=>!c.settled_at),paid=credits.filter(c=>c.settled_at)
const totals=master?'<article style="border-color:#ac864d"><h2>Repasses aos parceiros</h2><div class="prrow"><span>A pagar agora<br><b>'+sum(open)+'</b></span><span>Já repassado<br><b>'+sum(paid)+'</b></span><span>Comissões geradas<br><b>'+sum(credits)+'</b></span></div><small>Todos os períodos · '+open.length+' repasses pendentes. Faça o Pix antes de marcar como pago.</small></article>':''
people.sort((a,b)=>Number(open.some(c=>c.partner_id===b.user_id))-Number(open.some(c=>c.partner_id===a.user_id)))
root.innerHTML=totals+'<div class="prrow"><span>'+(master?people.length+' parceiros · '+people.filter(p=>p.status==='pending').length+' em análise':'Meu painel')+'</span><button data-action="reload">Atualizar</button></div>'+people.map(p=>{
const stores=refs.filter(r=>r.parceiro===p.user_id),list=credits.filter(c=>c.partner_id===p.user_id).sort((a,b)=>Number(!!a.settled_at)-Number(!!b.settled_at)),link=new URL('./?ref='+encodeURIComponent(p.instagram.trim().replace(/^@/,'').toLowerCase()),location.href).href
return '<article data-id="'+p.user_id+'"><small>'+state[p.status]+' · Desde '+date(p.created_at)+'</small><h2>'+escape(p.full_name)+'</h2><b>'+p.commission_pct+'% por mensalidade</b>'+
(master?'<p>'+escape(p.instagram)+' · WhatsApp '+escape(p.whatsapp)+'<br>Pix · '+escape(p.pix_key)+'</p><div class="prrow"><select aria-label="Situação">'+['pending','active','suspended'].map(k=>'<option value="'+k+'" '+(p.status===k?'selected':'')+'>'+state[k]+'</option>').join('')+'</select><label> Comissão (%) <input type="number" min="0" max="100" step=".01" required value="'+p.commission_pct+'"></label><button data-action="save">Salvar</button></div>':'')+
(p.status==='active'?'<div class="prrow"><span>'+escape(link)+'</span><button data-action="copy">Copiar link</button></div><p>Quem se cadastrar pelo seu link ganha 5% nas três primeiras mensalidades, além dos 15 dias grátis. A comissão é gerada após cada pagamento confirmado. Os 5% de boas-vindas não reduzem sua comissão. Descontos recorrentes reduzem a base de cálculo.</p>':master?'':p.status==='pending'?'<p>Seu link ficará disponível após a aprovação da MENUX.</p>':'<p>Parceria suspensa. Entre em contato com a MENUX.</p>')+
'<div class="prrow"><span>Lojas indicadas<br><b>'+stores.length+'</b></span><span>'+(master?'A pagar':'A receber')+'<br><b>'+sum(list.filter(c=>!c.settled_at))+'</b></span><span>'+(master?'Já pago':'Recebido')+'<br><b>'+sum(list.filter(c=>c.settled_at))+'</b></span></div><details '+(!master||list.some(c=>!c.settled_at)?'open':'')+'><summary>Indicações e comissões</summary>'+
(stores.map(r=>'<div class="prrow"><span>'+escape(r.loja)+'<br><small style="color:#a7e4b6">✓ Cadastro confirmado</small><br><small>'+ (list.some(c=>c.restaurant_id===r.restaurante)?'Comissão gerada · '+sum(list.filter(c=>c.restaurant_id===r.restaurante)):'Nenhuma comissão gerada')+'</small></span>'+date(r.desde)+' · '+escape(state[r.situacao]||r.situacao||'Sem plano')+'</div>').join('')||'<p>Ainda sem indicações.</p>')+
'<h3>Histórico de comissões</h3>'+(list.map(c=>'<div class="prrow"><span>'+escape(stores.find(r=>r.restaurante===c.restaurant_id)?.loja||'Loja')+' · '+date(c.created_at)+'<br><small>'+(c.welcome_installment?'Boas-vindas · '+c.welcome_installment+'/3 · 5%<br>':'')+(c.plan_amount!=null?'Plano '+money(c.plan_amount)+' · ':'')+'Loja pagou '+money(c.payment_amount)+'<br>Base da comissão '+money(c.commission_base??c.payment_amount)+' × '+c.commission_pct+'%'+(master?'<br>Fica para a MENUX após o repasse · '+money(c.payment_amount-c.commission_amount):'')+'</small></span><b>'+money(c.commission_amount)+'</b>'+(c.settled_at?'Pago em '+date(c.settled_at)+' '+escape(c.settlement_reference):master?'<button data-action="settle" data-pay="'+c.payment_id+'">Marcar como pago</button>':'A receber')+'</div>').join('')||'<p>Nenhuma mensalidade confirmada.</p>')+'</details></article>'
}).join('')
}
root.onclick=async e=>{
const b=e.target.closest('button');if(!b)return
const box=b.closest('article'),id=box?.dataset.id
b.disabled=true
try{
switch(b.dataset.action){
case 'copy':await navigator.clipboard.writeText(b.previousElementSibling.textContent);b.textContent='Copiado!';return
case 'save':{
const field=box.querySelector('input'),status=box.querySelector('select').value
if(!field.reportValidity())return
if(status==='active'&&+field.value<=0)throw Error('Informe um percentual acima de zero para ativar.')
await read(db.from('menux_partners').update({status,commission_pct:+field.value}).eq('user_id',id).select('user_id').single());break}
case 'settle':{
const ref=prompt('Confirme somente após pagar '+b.previousElementSibling.textContent+' a '+box.querySelector('h2').textContent+' por Pix. Informe a referência do comprovante. Nenhum dinheiro será enviado aqui.')
if(!ref?.trim())return
await read(db.from('menux_partner_commissions').update({settled_at:new Date().toISOString(),settlement_reference:ref.trim()}).eq('payment_id',b.dataset.pay).is('settled_at',null).select('payment_id').single());break}
}
await render()
}catch(err){warn(err)}finally{b.disabled=false}
}
if(master){document.querySelector('[data-master-tab="partners"]').addEventListener('click',()=>render().catch(warn));return}
function signed(user){
uid=user.id;el('conta').hidden=true;el('conta').querySelectorAll('input').forEach(i=>i.disabled=true)
el('entrada').textContent='Sair';el('entrada').onclick=async e=>{e.preventDefault();await db.auth.signOut();location.replace('login.html')}
}
try{
const {session}=await read(db.auth.getSession())
if(session){signed(session.user);await render()}else form.hidden=false
}catch(err){warn(err)}
form.onsubmit=async e=>{
e.preventDefault();const b=e.submitter;b.disabled=true
try{
const f=Object.fromEntries(new FormData(form)),full_name=f.full_name.trim(),whatsapp=f.whatsapp.replace(/\D/g,''),instagram=f.instagram.trim(),pix_key=f.pix_key.trim()
if(!/^\S+\s+\S+/.test(full_name)||whatsapp.length!==11||!instagram||!pix_key)throw Error('Confira o nome completo, WhatsApp com 11 dígitos, Instagram e chave Pix.')
if(!/^@?[a-zA-Z0-9_.]{1,30}$/.test(instagram))throw Error('Informe só o nome de usuário do Instagram, por exemplo @sualoja.')
if(!uid){
if(f.senha!==f.confirmar)throw Error('As senhas não coincidem.')
const data=await read(db.auth.signUp({email:f.email.trim(),password:f.senha,options:{emailRedirectTo:new URL('parceiros.html',location.href).href,data:{menux_partner_request:true}}}))
if(!data.session)throw Error('Verifique seu e-mail ou entre com sua conta para finalizar o cadastro.')
signed(data.user)
}
await read(db.from('menux_partners').insert({user_id:uid,full_name,whatsapp,instagram,pix_key}))
form.hidden=true;el('aviso').textContent='';await render()
}catch(err){warn(err)}finally{b.disabled=false}
}
})()