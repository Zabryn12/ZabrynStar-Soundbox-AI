const json=(data,status=200)=>new Response(JSON.stringify(data),{status,headers:{'Content-Type':'application/json','Cache-Control':'no-store','X-Content-Type-Options':'nosniff'}});
const validDevice=x=>typeof x==='string'&&/^[a-f0-9]{64}$/.test(x);
const enc=new TextEncoder();
const b64url=b=>btoa(String.fromCharCode(...new Uint8Array(b))).replace(/\+/g,'-').replace(/\//g,'_').replace(/=+$/,'');
async function authorized(req,env){
 if(!env.ADMIN_TOKEN||env.ADMIN_TOKEN.length<32)return false;
 const a=await crypto.subtle.digest('SHA-256',enc.encode(req.headers.get('Authorization')||''));
 const b=await crypto.subtle.digest('SHA-256',enc.encode('Bearer '+env.ADMIN_TOKEN));
 let d=0; for(let i=0;i<32;i++)d|=new Uint8Array(a)[i]^new Uint8Array(b)[i];return d===0;
}
async function sign(env,device,plan,end){
 const pem=env.ISSUER_PRIVATE_KEY.replace(/-----[^-]+-----/g,'').replace(/\s/g,'');
 const key=await crypto.subtle.importKey('pkcs8',Uint8Array.from(atob(pem),c=>c.charCodeAt(0)),{name:'RSASSA-PKCS1-v1_5',hash:'SHA-256'},false,['sign']);
 const payload=enc.encode(`ZSB2O|${device}|${plan}|${end}`);
 return b64url(payload)+'.'+b64url(await crypto.subtle.sign('RSASSA-PKCS1-v1_5',key,payload));
}
export default {async fetch(req,env){try{
 const path=new URL(req.url).pathname;
 if(path==='/'&&req.method==='GET')return new Response(HTML,{headers:{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store','X-Frame-Options':'DENY','Content-Security-Policy':"default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'"}});
 if(path==='/api/lease'&&req.method==='POST'){
  const {device}=await req.json(); if(!validDevice(device))return json({error:'invalid device'},400);
  const row=await env.DB.prepare('SELECT plan,expires,enabled FROM customers WHERE device=?').bind(device).first();
  if(!row||!row.enabled||row.expires<=Date.now())return json({error:'inactive'},404);
  return json({token:await sign(env,device,row.plan,Math.min(row.expires,Date.now()+86400000))});
 }
 if(!path.startsWith('/api/admin/'))return json({error:'not found'},404);
 if(!await authorized(req,env))return json({error:'unauthorized'},401);
 if(path==='/api/admin/customers'&&req.method==='GET')return json((await env.DB.prepare('SELECT * FROM customers ORDER BY name LIMIT 1000').all()).results);
 if(path==='/api/admin/save'&&req.method==='POST'){
  const {device,name,plan,days}=await req.json();
  if(!validDevice(device)||typeof name!=='string'||!name.trim()||name.length>100||!['BASIC','PREMIUM'].includes(plan)||!Number.isInteger(days)||days<1||days>365)return json({error:'invalid input'},400);
  const now=Date.now();
  await env.DB.prepare('INSERT INTO customers(device,name,plan,expires,enabled) VALUES(?,?,?,?,1) ON CONFLICT(device) DO UPDATE SET name=excluded.name,plan=excluded.plan,expires=MAX(customers.expires,?)+?,enabled=1').bind(device,name.trim(),plan,now+days*86400000,now,days*86400000).run();return json({ok:true});
 }
 if(path==='/api/admin/disable'&&req.method==='POST'){
  const {device}=await req.json();if(!validDevice(device))return json({error:'invalid device'},400);
  await env.DB.prepare('UPDATE customers SET enabled=0 WHERE device=?').bind(device).run();return json({ok:true});
 }
 return json({error:'not found'},404);
 }catch(e){return json({error:'request failed'},500);}}};
const HTML=`<!doctype html><html lang="id"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>ZabrynStar Owner</title><style>body{font:15px system-ui;background:#f4f7f5;color:#17382d;max-width:1000px;margin:auto;padding:20px}section{background:white;border:1px solid #dce7e1;border-radius:12px;padding:18px;margin:14px 0}input,select,button{font:inherit;padding:10px;margin:4px;border:1px solid #b8cfc3;border-radius:8px;max-width:90%}button{background:#087f5b;color:white;cursor:pointer}table{width:100%;border-collapse:collapse}td,th{text-align:left;padding:10px;border-bottom:1px solid #ddd}small{color:#577368}.scroll{overflow:auto}</style><h1>ZabrynStar Owner</h1><small>Basic Rp15.000 · Premium Rp35.000 / 30 hari · kredit API terpisah</small><section><label>Token admin <input id="secret" type="password" autocomplete="off"></label><button id="load">Masuk / Muat ulang</button><button id="logout">Keluar</button><p id="msg" role="status"></p></section><section><h2>Aktivasi / Perpanjang</h2><form id="form"><input id="name" placeholder="Nama toko" maxlength="100" required><input id="device" placeholder="Kode perangkat (64 karakter)" required pattern="[a-f0-9]{64}"><select id="plan"><option>BASIC</option><option>PREMIUM</option></select><input id="days" type="number" min="1" max="365" value="30" required><button>Simpan & perpanjang</button></form><small>Perpanjangan menambah hari dari masa aktif yang tersisa; perubahan paket berlaku untuk seluruh sisa masa aktif.</small></section><section><h2>Pelanggan</h2><p id="stats"></p><div class="scroll"><table><thead><tr><th>Toko</th><th>Paket</th><th>Berakhir</th><th>Status</th><th>Aksi</th></tr></thead><tbody id="rows"></tbody></table></div></section><script>
const el=id=>document.getElementById(id);let token='';const msg=s=>el('msg').textContent=s;
async function api(path,data){const r=await fetch('/api/admin/'+path,{method:data?'POST':'GET',headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:data?JSON.stringify(data):undefined});if(!r.ok)throw Error('Gagal (HTTP '+r.status+')');return r.json()}
async function load(){try{const list=await api('customers');el('rows').replaceChildren();let active=0,premium=0;for(const x of list){const on=x.enabled&&x.expires>Date.now();if(on){active++;if(x.plan==='PREMIUM')premium++}const tr=document.createElement('tr');for(const v of [x.name,x.plan,new Date(x.expires).toLocaleString('id-ID'),on?'Aktif':x.enabled?'Kedaluwarsa':'Nonaktif']){const td=document.createElement('td');td.textContent=v;tr.append(td)}const td=document.createElement('td');const edit=document.createElement('button');edit.textContent='Perpanjang';edit.onclick=()=>{el('name').value=x.name;el('device').value=x.device;el('plan').value=x.plan;el('form').scrollIntoView()};const stop=document.createElement('button');stop.textContent='Nonaktifkan';stop.onclick=async()=>{if(confirm('Nonaktifkan lisensi toko ini?'))try{await api('disable',{device:x.device});await load()}catch(e){msg(e.message)}};td.append(edit,stop);tr.append(td);el('rows').append(tr)}el('stats').textContent=list.length+' pelanggan ditampilkan · '+active+' aktif · '+premium+' Premium aktif';msg('Data dimuat.')}catch(e){msg(e.message)}}
el('load').onclick=()=>{if(el('secret').value)token=el('secret').value;el('secret').value='';load()};el('logout').onclick=()=>{token='';el('secret').value='';el('rows').replaceChildren();el('stats').textContent='';msg('Keluar.')};el('form').onsubmit=async e=>{e.preventDefault();try{await api('save',{name:el('name').value,device:el('device').value,plan:el('plan').value,days:Number(el('days').value)});await load()}catch(e){msg(e.message)}};
</script></html>`;
